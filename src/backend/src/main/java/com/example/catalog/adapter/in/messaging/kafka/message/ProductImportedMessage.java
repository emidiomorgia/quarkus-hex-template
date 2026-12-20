package com.example.catalog.adapter.in.messaging.kafka.message;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Contratto dell'integration event in ingresso (topic {@code pim.product-imported.v1}).
 * <p>
 * Appartiene all'adapter: e' il formato concordato con il microservizio produttore, non un tipo del core.
 * I vincoli sui dati sono gli stessi di {@code CreateProductRequest}.
 * <pre>
 * {
 *   "eventId": "6f1c...", "eventType": "ProductImported", "occurredAt": "2026-12-19T10:00:00Z",
 *   "data": { "sku": "SKU-1", "name": "Mouse", "description": "...", "category": "peripherals",
 *             "price": 19.90, "stock": 10, "active": true }
 * }
 * </pre>
 */
public record ProductImportedMessage(
        @NotNull UUID eventId,
        @NotBlank String eventType,
        Instant occurredAt,
        @NotNull @Valid Data data) {

    public static final String EVENT_TYPE = "ProductImported";

    public record Data(
            @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String sku,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 2000) String description,
            @NotBlank @Size(max = 100) String category,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @NotNull @PositiveOrZero Integer stock,
            @NotNull Boolean active) {
    }
}
