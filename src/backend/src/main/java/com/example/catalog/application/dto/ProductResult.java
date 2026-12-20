package com.example.catalog.application.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * DTO di uscita dell'application service verso gli adapter di ingresso.
 * Evita che il modello interno arrivi fino al layer REST.
 */
public record ProductResult(
        Long id,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        int stock,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {
}
