package com.example.catalog.e2e;

import io.restassured.path.json.JsonPath;
import static org.junit.jupiter.api.Assertions.assertEquals;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;

/**
 * Versione reattiva di {@link SupplierResourceE2ETest}: gli stessi test, cambia solo {@code BASE}
 * (MongoDB Panache reattivo, stessa collection). In piu': stream NDJSON letto dal cursore MongoDB e lettura incrociata.
 */
@QuarkusTest
class ReactiveSupplierResourceE2ETest {

    private static final String BASE = "/api/v1/reactive/suppliers";
    private static final String OBJECT_ID = "^[0-9a-f]{24}$";
    /** ObjectId valido ma inesistente. */
    private static final String MISSING_ID = "000000000000000000000000";

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static Map<String, Object> supplierBody(String code, String name, String country,
                                                    List<String> categories, boolean active) {
        Map<String, Object> body = new HashMap<>();
        body.put("code", code);
        body.put("name", name);
        body.put("email", code.toLowerCase() + "@example.com");
        body.put("country", country);
        body.put("categories", categories);
        body.put("active", active);
        return body;
    }

    private static String create(Map<String, Object> body) {
        return given().contentType(ContentType.JSON).body(body)
                .when().post(BASE)
                .then().statusCode(201)
                .extract().jsonPath().getString("id");
    }

    // --------------------------------------------------------------- POST

    @Test
    void post_creates_supplier_and_returns_location() {
        String code = unique("SUP");

        given().contentType(ContentType.JSON)
                .body(supplierBody(code, "Periferiche Srl", "it", List.of(" Audio ", "audio", "video"), true))
                .when().post(BASE)
                .then()
                .statusCode(201)
                .header("Location", containsString(BASE + "/"))
                .body("id", matchesPattern(OBJECT_ID))
                .body("code", equalTo(code))
                .body("country", equalTo("IT"))
                .body("categories", contains("audio", "video"))
                .body("createdAt", notNullValue());
    }

    @Test
    void post_with_invalid_body_returns_400() {
        given().contentType(ContentType.JSON)
                .body(Map.of("code", "", "name", "", "email", "non-una-mail", "country", "ITA"))
                .when().post(BASE)
                .then()
                .statusCode(400);
    }

    @Test
    void post_with_duplicate_code_returns_409() {
        String code = unique("DUP");
        create(supplierBody(code, "Primo", "IT", List.of(), true));

        given().contentType(ContentType.JSON)
                .body(supplierBody(code, "Secondo", "FR", List.of(), true))
                .when().post(BASE)
                .then()
                .statusCode(409)
                .body("code", equalTo("DUPLICATE_SUPPLIER_CODE"));
    }

    // ----------------------------------------------------------- GET /{id}

    @Test
    void get_by_id_returns_supplier() {
        String code = unique("GET");
        String id = create(supplierBody(code, "Periferiche Srl", "IT", List.of("audio"), true));

        given().when().get(BASE + "/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("code", equalTo(code))
                .body("email", equalTo(code.toLowerCase() + "@example.com"))
                .body("categories", contains("audio"));
    }

    @Test
    void get_by_id_missing_returns_404() {
        given().when().get(BASE + "/{id}", MISSING_ID)
                .then()
                .statusCode(404)
                .body("code", equalTo("SUPPLIER_NOT_FOUND"))
                .body("path", endsWith("/" + MISSING_ID));
    }

    @Test
    void get_by_malformed_id_returns_404() {
        given().when().get(BASE + "/{id}", "non-un-id")
                .then()
                .statusCode(404)
                .body("code", equalTo("SUPPLIER_NOT_FOUND"));
    }

    // ------------------------------------------------- GET / con querystring

    @Test
    void get_collection_applies_filters_sort_and_paging() {
        String tag = unique("tag").toLowerCase();
        create(supplierBody(unique("S"), "Periferiche Nord", "IT", List.of(tag, "peripherals"), true));
        create(supplierBody(unique("S"), "Periferiche Sud", "IT", List.of(tag), true));
        create(supplierBody(unique("S"), "Periferiche Vecchie", "IT", List.of(tag), false));
        create(supplierBody(unique("S"), "Audio France", "FR", List.of(tag), true));

        given()
                .queryParam("name", "PERIFERICHE")
                .queryParam("country", "it")
                .queryParam("category", tag.toUpperCase())
                .queryParam("active", true)
                .queryParam("sort", "name")
                .queryParam("direction", "desc")
                .when().get(BASE)
                .then()
                .statusCode(200)
                .body("totalElements", equalTo(2))
                .body("items", hasSize(2))
                .body("items[0].name", equalTo("Periferiche Sud"))
                .body("items[1].name", equalTo("Periferiche Nord"));

        given()
                .queryParam("category", tag)
                .queryParam("sort", "name")
                .queryParam("page", 1)
                .queryParam("size", 3)
                .when().get(BASE)
                .then()
                .statusCode(200)
                .body("totalElements", equalTo(4))
                .body("totalPages", equalTo(2))
                .body("page", equalTo(1))
                .body("items", hasSize(1))
                .body("items[0].name", equalTo("Periferiche Vecchie"));
    }

    @Test
    void get_collection_with_invalid_params_returns_400() {
        given().queryParam("size", 1000)
                .when().get(BASE)
                .then().statusCode(400);

        given().queryParam("sort", "email")
                .when().get(BASE)
                .then().statusCode(400);

        given().queryParam("country", "ITA")
                .when().get(BASE)
                .then().statusCode(400);
    }

    // ----------------------------------------------------------- PUT /{id}

    @Test
    void put_replaces_all_fields() {
        String id = create(supplierBody(unique("PUT"), "Vecchio", "IT", List.of("audio"), true));
        String newCode = unique("PUT");

        given().contentType(ContentType.JSON)
                .body(Map.of(
                        "code", newCode,
                        "name", "Nuovo",
                        "email", "nuovo@example.com",
                        "country", "de",
                        "active", false))
                .when().put(BASE + "/{id}", id)
                .then()
                .statusCode(200)
                .body("code", equalTo(newCode))
                .body("name", equalTo("Nuovo"))
                .body("email", equalTo("nuovo@example.com"))
                .body("country", equalTo("DE"))
                .body("categories", empty())
                .body("active", equalTo(false));
    }

    @Test
    void put_missing_returns_404() {
        given().contentType(ContentType.JSON)
                .body(supplierBody(unique("PUT"), "X", "IT", List.of(), true))
                .when().put(BASE + "/{id}", MISSING_ID)
                .then().statusCode(404);
    }

    // --------------------------------------------------------- PATCH /{id}

    @Test
    void patch_changes_only_provided_fields() {
        String code = unique("PATCH");
        String id = create(supplierBody(code, "Cuffie Srl", "IT", List.of("audio"), true));

        given().contentType(ContentType.JSON)
                .body(Map.of("country", "fr", "active", false))
                .when().patch(BASE + "/{id}", id)
                .then()
                .statusCode(200)
                .body("code", equalTo(code))
                .body("name", equalTo("Cuffie Srl"))
                .body("categories", contains("audio"))
                .body("country", equalTo("FR"))
                .body("active", equalTo(false));

        // la modifica e' persistita
        given().when().get(BASE + "/{id}", id)
                .then().statusCode(200)
                .body("country", equalTo("FR"));
    }

    @Test
    void patch_categories_replaces_the_list() {
        String id = create(supplierBody(unique("PATCH"), "Cuffie Srl", "IT", List.of("audio", "video"), true));

        given().contentType(ContentType.JSON)
                .body(Map.of("categories", List.of("Office")))
                .when().patch(BASE + "/{id}", id)
                .then()
                .statusCode(200)
                .body("categories", contains("office"));
    }

    @Test
    void patch_with_invalid_value_returns_400() {
        String id = create(supplierBody(unique("PATCH"), "Cuffie Srl", "IT", List.of(), true));

        given().contentType(ContentType.JSON)
                .body(Map.of("email", "non-una-mail"))
                .when().patch(BASE + "/{id}", id)
                .then().statusCode(400);
    }

    // -------------------------------------------------------- DELETE /{id}

    @Test
    void delete_removes_supplier() {
        String id = create(supplierBody(unique("DEL"), "Da eliminare", "IT", List.of(), true));

        given().when().delete(BASE + "/{id}", id)
                .then().statusCode(204);

        given().when().get(BASE + "/{id}", id)
                .then().statusCode(404);

        given().when().delete(BASE + "/{id}", id)
                .then().statusCode(404);
    }

    // ------------------------------------------------- solo stack reattivo

    @Test
    void stream_returns_ndjson_from_the_mongodb_cursor() {
        String tag = unique("stream").toLowerCase();
        create(supplierBody(unique("B"), "Bravo", "IT", List.of(tag), true));
        create(supplierBody(unique("A"), "Alfa", "IT", List.of(tag), true));
        create(supplierBody(unique("C"), "Charlie", "FR", List.of(tag), true));

        String body = given().accept("application/x-ndjson")
                .queryParam("category", tag)
                .queryParam("country", "IT")
                .queryParam("sort", "name")
                .queryParam("direction", "desc")
                .when().get(BASE + "/stream")
                .then()
                .statusCode(200)
                .contentType(containsString("application/x-ndjson"))
                .extract().asString();

        assertEquals(List.of("Bravo", "Alfa"), body.lines().filter(line -> !line.isBlank())
                .map(line -> JsonPath.from(line).getString("name")).toList());
    }

    @Test
    void same_collection_as_the_blocking_stack() {
        String code = unique("CROSS");
        String id = given().contentType(ContentType.JSON)
                .body(supplierBody(code, "Creato dal bloccante", "IT", List.of("cross"), true))
                .when().post("/api/v1/suppliers")
                .then().statusCode(201)
                .extract().jsonPath().getString("id");

        given().when().get(BASE + "/{id}", id)
                .then().statusCode(200)
                .body("code", equalTo(code));

        given().when().delete(BASE + "/{id}", id).then().statusCode(204);
        given().when().get("/api/v1/suppliers/{id}", id).then().statusCode(404);
    }
}
