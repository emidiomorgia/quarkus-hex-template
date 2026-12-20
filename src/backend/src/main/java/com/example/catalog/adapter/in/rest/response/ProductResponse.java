package com.example.catalog.adapter.in.rest.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "ProductResponse", description = "Rappresentazione REST di un prodotto")
public record ProductResponse(
        @Schema(example = "42") Long id,
        @Schema(example = "SKU-0001") String sku,
        @Schema(example = "Tastiera meccanica") String name,
        @Schema(example = "Layout ITA, switch rossi") String description,
        @Schema(example = "peripherals") String category,
        @Schema(example = "89.90") BigDecimal price,
        @Schema(example = "25") int stock,
        @Schema(example = "true") boolean active,
        @Schema(example = "2026-12-19T10:15:30Z") Instant createdAt,
        @Schema(example = "2026-12-19T10:15:30Z") Instant updatedAt) {
}
