package com.example.catalog.e2e;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@QuarkusTest
class HealthAndOpenApiE2ETest {

    @Test
    void liveness_is_up() {
        given().when().get("/q/health/live")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks.name", hasItem("catalog-service"));
    }

    @Test
    void readiness_includes_database() {
        given().when().get("/q/health/ready")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks.name", hasItem(containsString("Database connections health check")));
    }

    @Test
    void readiness_includes_mongodb() {
        given().when().get("/q/health/ready")
                .then()
                .statusCode(200)
                .body("checks.name", hasItem(containsString("MongoDB")));
    }

    @Test
    void readiness_includes_kafka() {
        given().when().get("/q/health/ready")
                .then()
                .statusCode(200)
                .body("checks.name", hasItem(containsString("Kafka")));
    }

    @Test
    void startup_is_up() {
        given().when().get("/q/health/started")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }

    @Test
    void openapi_document_describes_products_and_suppliers_api() {
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .body("info.title", equalTo("Catalog API"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/products"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/products/{id}"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/suppliers"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/suppliers/{id}"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/category-insights/{category}"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/reactive/products"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/reactive/products/stream"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/reactive/products/{id}"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/reactive/suppliers"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/reactive/suppliers/stream"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/reactive/suppliers/{id}"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/reactive/category-insights/{category}"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/ddd/reservations"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/ddd/reservations/{id}"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/ddd/stock-items"))
                .body("paths", org.hamcrest.Matchers.hasKey("/api/v1/ddd/stock-items/{sku}"));
    }
}
