package com.example.catalog.adapter.out.messaging.kafka.message;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Contratto dell'integration event in uscita (topic {@code catalog.product-created.v1}, chiave = SKU).
 * <p>
 * E' il formato pubblico verso gli altri microservizi: cambia solo in modo retrocompatibile,
 * altrimenti si crea un nuovo topic versionato. Per questo non coincide con {@code Product}.
 */
public record ProductCreatedMessage(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        Data data) {

    public static final String EVENT_TYPE = "ProductCreated";

    public record Data(
            Long id,
            String sku,
            String name,
            String description,
            String category,
            BigDecimal price,
            int stock,
            boolean active,
            Instant createdAt) {
    }
}
