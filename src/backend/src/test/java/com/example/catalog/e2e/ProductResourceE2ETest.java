package com.example.catalog.e2e;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.config.JsonConfig;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

/**
 * Test end-to-end: HTTP reale -> resource -> application service -> adapter Panache -> PostgreSQL.
 * Il database e' avviato da Quarkus Dev Services (serve Docker o Podman).
 * Ogni test usa SKU e categoria univoci, quindi i test sono indipendenti dall'ordine.
 */
@QuarkusTest
class ProductResourceE2ETest {

    private static final String BASE = "/api/v1/products";

    @BeforeAll
    static void configureRestAssured() {
        RestAssured.config = RestAssured.config()
                .jsonConfig(JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.DOUBLE));
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static Map<String, Object> productBody(String sku, String name, String category, double price, int stock, boolean active) {
        return Map.of(
                "sku", sku,
                "name", name,
                "description", "descrizione di " + name,
                "category", category,
                "price", price,
                "stock", stock,
                "active", active);
    }

    private static long create(Map<String, Object> body) {
        return given().contentType(ContentType.JSON).body(body)
                .when().post(BASE)
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    // --------------------------------------------------------------- POST

    @Test
    void post_creates_product_and_returns_location() {
        String sku = unique("SKU");

        given().contentType(ContentType.JSON)
                .body(productBody(sku, "Tastiera meccanica", "peripherals", 89.90, 25, true))
                .when().post(BASE)
                .then()
                .statusCode(201)
                .header("Location", containsString(BASE + "/"))
                .body("id", notNullValue())
                .body("sku", equalTo(sku))
                .body("price", equalTo(89.90))
                .body("stock", equalTo(25))
                .body("createdAt", notNullValue());
    }

    @Test
    void post_with_invalid_body_returns_400() {
        given().contentType(ContentType.JSON)
                .body(Map.of("sku", "", "name", "", "price", -1))
                .when().post(BASE)
                .then()
                .statusCode(400);
    }

    @Test
    void post_with_duplicate_sku_returns_409() {
        String sku = unique("DUP");
        create(productBody(sku, "Primo", "peripherals", 10.0, 1, true));

        given().contentType(ContentType.JSON)
                .body(productBody(sku, "Secondo", "peripherals", 12.0, 1, true))
                .when().post(BASE)
                .then()
                .statusCode(409)
                .body("code", equalTo("DUPLICATE_SKU"));
    }

    // ----------------------------------------------------------- GET /{id}

    @Test
    void get_by_id_returns_product() {
        String sku = unique("GET");
        long id = create(productBody(sku, "Mouse", "peripherals", 19.90, 5, true));

        given().when().get(BASE + "/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo((int) id))
                .body("sku", equalTo(sku))
                .body("name", equalTo("Mouse"));
    }

    @Test
    void get_by_id_missing_returns_404() {
        given().when().get(BASE + "/{id}", 999_999_999)
                .then()
                .statusCode(404)
                .body("code", equalTo("PRODUCT_NOT_FOUND"))
                .body("path", endsWith("/999999999"));
    }

    // ------------------------------------------------- GET / con querystring

    @Test
    void get_collection_applies_filters_sort_and_paging() {
        String category = unique("cat");
        create(productBody(unique("S"), "Mouse ottico", category, 15.00, 1, true));
        create(productBody(unique("S"), "Mouse wireless", category, 35.00, 1, true));
        create(productBody(unique("S"), "Mouse vintage", category, 5.00, 1, false));
        create(productBody(unique("S"), "Monitor 27", category, 299.00, 1, true));

        given()
                .queryParam("name", "mouse")
                .queryParam("category", category)
                .queryParam("minPrice", "10")
                .queryParam("maxPrice", "40")
                .queryParam("active", true)
                .queryParam("sort", "price")
                .queryParam("direction", "desc")
                .when().get(BASE)
                .then()
                .statusCode(200)
                .body("totalElements", equalTo(2))
                .body("items", hasSize(2))
                .body("items[0].name", equalTo("Mouse wireless"))
                .body("items[1].name", equalTo("Mouse ottico"));

        given()
                .queryParam("category", category)
                .queryParam("sort", "price")
                .queryParam("page", 1)
                .queryParam("size", 3)
                .when().get(BASE)
                .then()
                .statusCode(200)
                .body("totalElements", equalTo(4))
                .body("totalPages", equalTo(2))
                .body("page", equalTo(1))
                .body("items", hasSize(1))
                .body("items[0].name", equalTo("Monitor 27"));
    }

    @Test
    void get_collection_with_invalid_paging_returns_400() {
        given().queryParam("size", 1000)
                .when().get(BASE)
                .then().statusCode(400);

        given().queryParam("sort", "password")
                .when().get(BASE)
                .then().statusCode(400);
    }

    // ----------------------------------------------------------- PUT /{id}

    @Test
    void put_replaces_all_fields() {
        long id = create(productBody(unique("PUT"), "Vecchio", "peripherals", 10.0, 1, true));
        String newSku = unique("PUT");

        given().contentType(ContentType.JSON)
                .body(Map.of(
                        "sku", newSku,
                        "name", "Nuovo",
                        "category", "office",
                        "price", 11.50,
                        "stock", 9,
                        "active", false))
                .when().put(BASE + "/{id}", id)
                .then()
                .statusCode(200)
                .body("sku", equalTo(newSku))
                .body("name", equalTo("Nuovo"))
                .body("description", nullValue())
                .body("category", equalTo("office"))
                .body("price", equalTo(11.50))
                .body("stock", equalTo(9))
                .body("active", equalTo(false));
    }

    @Test
    void put_missing_returns_404() {
        given().contentType(ContentType.JSON)
                .body(productBody(unique("PUT"), "X", "c", 1.0, 1, true))
                .when().put(BASE + "/{id}", 999_999_998)
                .then().statusCode(404);
    }

    // --------------------------------------------------------- PATCH /{id}

    @Test
    void patch_changes_only_provided_fields() {
        String sku = unique("PATCH");
        long id = create(productBody(sku, "Cuffie", "audio", 59.90, 4, true));

        given().contentType(ContentType.JSON)
                .body(Map.of("price", 49.90, "active", false))
                .when().patch(BASE + "/{id}", id)
                .then()
                .statusCode(200)
                .body("sku", equalTo(sku))
                .body("name", equalTo("Cuffie"))
                .body("stock", equalTo(4))
                .body("price", equalTo(49.90))
                .body("active", equalTo(false));

        // la modifica e' persistita
        given().when().get(BASE + "/{id}", id)
                .then().statusCode(200)
                .body("price", equalTo(49.90));
    }

    @Test
    void patch_with_invalid_value_returns_400() {
        long id = create(productBody(unique("PATCH"), "Cuffie", "audio", 59.90, 4, true));

        given().contentType(ContentType.JSON)
                .body(Map.of("stock", -5))
                .when().patch(BASE + "/{id}", id)
                .then().statusCode(400);
    }

    // -------------------------------------------------------- DELETE /{id}

    @Test
    void delete_removes_product() {
        long id = create(productBody(unique("DEL"), "Da eliminare", "misc", 1.0, 1, true));

        given().when().delete(BASE + "/{id}", id)
                .then().statusCode(204);

        given().when().get(BASE + "/{id}", id)
                .then().statusCode(404);

        given().when().delete(BASE + "/{id}", id)
                .then().statusCode(404);
    }
}
