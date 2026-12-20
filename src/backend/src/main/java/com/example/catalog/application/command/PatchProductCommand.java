package com.example.catalog.application.command;

import java.math.BigDecimal;

/**
 * Aggiornamento parziale (PATCH): un campo null significa "non modificare".
 */
public record PatchProductCommand(
        Long id,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        Integer stock,
        Boolean active) {
}
