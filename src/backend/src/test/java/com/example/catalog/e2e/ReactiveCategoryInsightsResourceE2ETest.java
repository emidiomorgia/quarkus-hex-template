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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

/**
 * Versione reattiva di {@link CategoryInsightsResourceE2ETest}: query Hibernate Reactive || simulazione su pool CPU,
 * combinate con {@code Uni.combine()}. Stessi scenari, stesse risposte.
 * Ogni test usa una categoria univoca, quindi le statistiche contano solo i propri prodotti.
 */
@QuarkusTest
class ReactiveCategoryInsightsResourceE2ETest {

    private static final String BASE = "/api/v1/reactive/category-insights";

    /** Stessa configurazione di ProductResourceE2ETest: i decimali JSON si confrontano come double. */
    @BeforeAll
    static void configureRestAssured() {
        RestAssured.config = RestAssured.config()
                .jsonConfig(JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.DOUBLE));
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static void createProduct(String category, double price, int stock, boolean active) {
        given().contentType(ContentType.JSON)
                .body(Map.of("sku", unique("SKU"), "name", "Prodotto", "category", category,
                        "price", price, "stock", stock, "active", active))
                .when().post("/api/v1/reactive/products")
                .then().statusCode(201);
    }

    @Test
    void returns_statistics_and_simulation_for_the_category() {
        String category = unique("insights");
        createProduct(category, 10.00, 5, true);
        createProduct(category, 30.00, 3, false);

        given().queryParam("simulations", 20_000)
                .when().get(BASE + "/" + category)
                .then()
                .statusCode(200)
                .body("category", equalTo(category))
                .body("statistics.productCount", equalTo(2))
                .body("statistics.activeCount", equalTo(1))
                .body("statistics.averagePrice", equalTo(20.0))
                .body("statistics.minPrice", equalTo(10.0))
                .body("statistics.maxPrice", equalTo(30.0))
                .body("statistics.totalStock", equalTo(8))
                .body("demandSimulation.iterations", equalTo(20_000))
                .body("demandSimulation.expectedDailyDemand", greaterThan(0.0))
                .body("demandSimulation.stockoutProbability", notNullValue())
                .body("timings.totalMillis", greaterThanOrEqualTo(0));
    }

    @Test
    void category_is_case_insensitive_and_trimmed() {
        String category = unique("case");
        createProduct(category, 5.00, 1, true);

        given().queryParam("simulations", 1_000)
                .when().get(BASE + "/ " + category.toUpperCase() + " ")
                .then()
                .statusCode(200)
                .body("statistics.productCount", equalTo(1));
    }

    @Test
    void empty_category_returns_zero_counts_and_null_prices() {
        given().queryParam("simulations", 1_000)
                .when().get(BASE + "/" + unique("vuota"))
                .then()
                .statusCode(200)
                .body("statistics.productCount", equalTo(0))
                .body("statistics.averagePrice", nullValue())
                .body("demandSimulation.iterations", equalTo(1_000));
    }

    @Test
    void uses_default_simulations_when_not_given() {
        given().when().get(BASE + "/" + unique("default"))
                .then()
                .statusCode(200)
                .body("demandSimulation.iterations", equalTo(1_000_000));
    }

    @Test
    void rejects_simulations_out_of_range() {
        given().queryParam("simulations", 10)
                .when().get(BASE + "/peripherals")
                .then().statusCode(400);

        given().queryParam("simulations", 20_000_000)
                .when().get(BASE + "/peripherals")
                .then().statusCode(400);
    }
}
