package com.example.catalog.application.command;

import java.math.BigDecimal;

/** Sostituzione completa (PUT): tutti i campi sono obbligatori. */
public record ReplaceProductCommand(
        Long id,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        int stock,
        boolean active) {
}
