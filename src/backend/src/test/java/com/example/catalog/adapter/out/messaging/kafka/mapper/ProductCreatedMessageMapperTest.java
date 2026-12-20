package com.example.catalog.adapter.out.messaging.kafka.mapper;

import com.example.catalog.adapter.out.messaging.kafka.message.ProductCreatedMessage;
import com.example.catalog.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductCreatedMessageMapperTest {

    private final ProductCreatedMessageMapper mapper = Mappers.getMapper(ProductCreatedMessageMapper.class);

    @Test
    void maps_product_to_message_with_given_event_id_and_instant() {
        Instant created = Instant.parse("2026-01-01T10:00:00Z");
        Instant occurred = Instant.parse("2026-01-01T10:00:01Z");
        UUID eventId = UUID.randomUUID();
        var product = new Product(5L, "SKU-1", "Mouse", "desc", "peripherals",
                new BigDecimal("19.90"), 3, true, created, created);

        ProductCreatedMessage message = mapper.toMessage(product, eventId, occurred);

        assertEquals(eventId, message.eventId());
        assertEquals("ProductCreated", message.eventType());
        assertEquals(occurred, message.occurredAt());
        assertEquals(5L, message.data().id());
        assertEquals("SKU-1", message.data().sku());
        assertEquals("Mouse", message.data().name());
        assertEquals("desc", message.data().description());
        assertEquals("peripherals", message.data().category());
        assertEquals(new BigDecimal("19.90"), message.data().price());
        assertEquals(3, message.data().stock());
        assertTrue(message.data().active());
        assertEquals(created, message.data().createdAt());
    }
}
