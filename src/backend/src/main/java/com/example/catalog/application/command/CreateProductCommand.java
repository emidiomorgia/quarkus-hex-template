package com.example.catalog.application.command;

import java.math.BigDecimal;

public record CreateProductCommand(
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        int stock,
        boolean active) {
}
