package com.example.catalog.e2e;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.kafka.InjectKafkaCompanion;
import io.quarkus.test.kafka.KafkaCompanionResource;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.smallrye.reactive.messaging.kafka.companion.ConsumerTask;
import io.smallrye.reactive.messaging.kafka.companion.KafkaCompanion;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Integration event delle prenotazioni sul Kafka di Dev Services: uno per operazione confermata. */
@QuarkusTest
@QuarkusTestResource(KafkaCompanionResource.class)
class ReservationKafkaE2ETest {

    private static final String TOPIC = "catalog.stock-reservation.v1";
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    @InjectKafkaCompanion
    KafkaCompanion companion;

    private static List<JsonPath> eventsOf(ConsumerTask<String, String> task, String sku) {
        return task.getRecords().stream().map(r -> JsonPath.from(r.value()))
                .filter(json -> sku.equals(json.getString("data.sku"))).toList();
    }

    private static io.restassured.response.Response place(String sku, String customer, int quantity) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("sku", sku, "customerCode", customer, "quantity", quantity))
                .when().post("/api/v1/ddd/reservations");
    }

    @Test
    void emits_one_event_per_committed_operation_and_none_on_rollback() {
        String sku = "KAFKA-" + UUID.randomUUID().toString().substring(0, 8);
        given().contentType(ContentType.JSON).body(Map.of("sku", sku, "productName", "Mouse", "onHand", 100))
                .when().post("/api/v1/ddd/stock-items").then().statusCode(201);

        try (var events = companion.consumeStrings().fromTopics(TOPIC)) {
            String id = place(sku, "A", 50).then().statusCode(201).extract().jsonPath().getString("id");
            place(sku, "B", 50).then().statusCode(201);
            place(sku, "C", 10).then().statusCode(422); // rollback nel secondo handler
            given().when().delete("/api/v1/ddd/reservations/{id}", id).then().statusCode(204);

            await().atMost(TIMEOUT).until(() -> eventsOf(events, sku).size() >= 3);
            await().pollDelay(Duration.ofSeconds(2)).atMost(TIMEOUT).until(() -> eventsOf(events, sku).size() == 3);

            var ofFirst = eventsOf(events, sku).stream()
                    .filter(json -> id.equals(json.getString("data.reservationId"))).toList();
            assertEquals(List.of("StockReservationConfirmed", "StockReservationCancelled"),
                    ofFirst.stream().map(json -> json.getString("eventType")).toList());
            assertEquals(50, ofFirst.getFirst().getInt("data.available"));
            assertEquals(50, ofFirst.getLast().getInt("data.available"));
        }
    }
}
