package com.example.catalog.e2e;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sezione DDD + CQS su HTTP reale: bus asincroni, transazione unica sui due aggregati, regole di dominio.
 * Ogni test registra uno SKU univoco con giacenza 100, quindi i test sono indipendenti.
 */
@QuarkusTest
class ReservationResourceE2ETest {

    private static final String RESERVATIONS = "/api/v1/ddd/reservations";
    private static final String STOCK_ITEMS = "/api/v1/ddd/stock-items";

    private String sku;

    @BeforeEach
    void registerStock() {
        sku = "RES-" + UUID.randomUUID().toString().substring(0, 8);
        given().contentType(ContentType.JSON).body(Map.of("sku", sku, "productName", "Mouse", "onHand", 100))
                .when().post(STOCK_ITEMS)
                .then().statusCode(201).body("available", equalTo(100));
    }

    private ValidatableResponse place(String customer, int quantity) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("sku", sku, "customerCode", customer, "quantity", quantity, "note", "nota"))
                .when().post(RESERVATIONS).then();
    }

    private String placed(String customer, int quantity) {
        return place(customer, quantity).statusCode(201).extract().jsonPath().getString("id");
    }

    private void assertAllocated(int expected) {
        given().queryParam("sku", sku).when().get(STOCK_ITEMS).then().statusCode(200)
                .body("items", hasSize(1))
                .body("items[0].allocated", equalTo(expected))
                .body("items[0].available", equalTo(100 - expected));
    }

    private void assertReservations(int expected) {
        given().queryParam("sku", sku).when().get(RESERVATIONS).then().statusCode(200)
                .body("totalElements", equalTo(expected));
    }

    // ---------------------------------------------------------------- CRUD

    @Test
    void post_saves_both_aggregates() {
        String id = place("C1", 10).statusCode(201)
                .header("Location", containsString(RESERVATIONS + "/"))
                .body("sku", equalTo(sku))
                .body("productName", equalTo("Mouse"))
                .body("quantity", equalTo(10))
                .extract().jsonPath().getString("id");

        given().when().get(RESERVATIONS + "/{id}", id).then().statusCode(200).body("note", equalTo("nota"));
        assertAllocated(10);
    }

    @Test
    void put_and_patch_realign_the_stock() {
        String id = placed("C1", 10);

        given().contentType(ContentType.JSON).body(Map.of("quantity", 30))
                .when().put(RESERVATIONS + "/{id}", id)
                .then().statusCode(200).body("quantity", equalTo(30)).body("note", nullValue());
        assertAllocated(30);

        given().contentType(ContentType.JSON).body(Map.of("quantity", 5))
                .when().patch(RESERVATIONS + "/{id}", id)
                .then().statusCode(200).body("quantity", equalTo(5));
        assertAllocated(5);

        given().contentType(ContentType.JSON).body(Map.of("note", "solo nota"))
                .when().patch(RESERVATIONS + "/{id}", id)
                .then().statusCode(200).body("quantity", equalTo(5)).body("note", equalTo("solo nota"));
        assertAllocated(5);
    }

    @Test
    void delete_releases_the_stock() {
        String id = placed("C1", 10);

        given().when().delete(RESERVATIONS + "/{id}", id).then().statusCode(204);

        assertAllocated(0);
        given().when().get(RESERVATIONS + "/{id}", id).then().statusCode(404)
                .body("code", equalTo("RESERVATION_NOT_FOUND"));
        given().when().delete(RESERVATIONS + "/{id}", id).then().statusCode(404);
    }

    @Test
    void search_filters_sorts_and_pages() {
        placed("ALFA", 3);
        placed("BETA", 7);
        placed("ALFA", 5);

        given().queryParam("sku", sku).queryParam("customerCode", "alfa")
                .queryParam("sort", "quantity").queryParam("direction", "asc")
                .when().get(RESERVATIONS).then().statusCode(200)
                .body("items.quantity", contains(3, 5));
        given().queryParam("sku", sku).queryParam("sort", "quantity").queryParam("size", 2)
                .when().get(RESERVATIONS).then().statusCode(200)
                .body("items.quantity", contains(7, 5))
                .body("totalElements", equalTo(3))
                .body("totalPages", equalTo(2));
        // "_" nel filtro e' un carattere, non il jolly di LIKE
        given().queryParam("sku", sku.replace('-', '_'))
                .when().get(RESERVATIONS).then().statusCode(200).body("totalElements", equalTo(0));
    }

    @Test
    void invalid_requests_return_400() {
        place("C1", 0).statusCode(400);
        given().contentType(ContentType.JSON).body(Map.of("sku", sku))
                .when().post(RESERVATIONS).then().statusCode(400);
        given().queryParam("sort", "note").when().get(RESERVATIONS).then().statusCode(400);
        given().queryParam("size", 1000).when().get(STOCK_ITEMS).then().statusCode(400);
    }

    // ------------------------------------------------------ regole di dominio

    @Test
    void unknown_sku_returns_404() {
        given().contentType(ContentType.JSON)
                .body(Map.of("sku", "NOPE-" + sku, "customerCode", "C1", "quantity", 1))
                .when().post(RESERVATIONS).then().statusCode(404).body("code", equalTo("STOCK_ITEM_NOT_FOUND"));
    }

    @Test
    void customer_share_spans_all_the_reservations_of_the_customer() {
        placed("C1", 30);

        place("C1", 21).statusCode(422).body("code", equalTo("CUSTOMER_SHARE_EXCEEDED"));
        assertAllocated(30);
        place("C1", 20).statusCode(201);
        place("C2", 50).statusCode(201);
    }

    @Test
    void failure_on_the_second_aggregate_rolls_back_the_first() {
        placed("A", 50);
        placed("B", 50);

        // La quota di C e' rispettata: fallisce StockItem, nell'handler del domain event
        place("C", 10).statusCode(422).body("code", equalTo("INSUFFICIENT_STOCK"));

        assertReservations(2);
        assertAllocated(100);
    }

    @Test
    void stock_item_rules() {
        placed("C1", 40);

        given().contentType(ContentType.JSON).body(Map.of("onHand", 39))
                .when().patch(STOCK_ITEMS + "/{sku}", sku)
                .then().statusCode(422).body("code", equalTo("STOCK_BELOW_ALLOCATED"));
        given().contentType(ContentType.JSON).body(Map.of("onHand", 60))
                .when().patch(STOCK_ITEMS + "/{sku}", sku)
                .then().statusCode(200).body("available", equalTo(20));
        given().contentType(ContentType.JSON).body(Map.of("sku", sku, "productName", "Altro", "onHand", 1))
                .when().post(STOCK_ITEMS)
                .then().statusCode(409).body("code", equalTo("DUPLICATE_STOCK_ITEM"));
    }

    // ----------------------------------------------------------- concorrenza

    @Test
    void concurrent_requests_never_break_the_customer_share() throws Exception {
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            requests.add(() -> place("C1", 10).extract().statusCode());
        }

        Map<Integer, Integer> outcomes = new HashMap<>();
        try (var pool = Executors.newFixedThreadPool(12)) {
            for (Future<Integer> response : pool.invokeAll(requests)) {
                outcomes.merge(response.get(), 1, Integer::sum);
            }
        }

        int created = outcomes.getOrDefault(201, 0);
        int conflicts = outcomes.getOrDefault(409, 0);
        int rejected = outcomes.getOrDefault(422, 0);
        assertEquals(12, created + conflicts + rejected, () -> "Esiti inattesi: " + outcomes);
        assertTrue(created >= 1 && created <= 5, () -> "Esiti: " + outcomes);
        assertReservations(created);
        assertAllocated(created * 10);
    }
}
