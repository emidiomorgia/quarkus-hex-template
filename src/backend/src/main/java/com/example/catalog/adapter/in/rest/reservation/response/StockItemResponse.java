package com.example.catalog.adapter.in.rest.reservation.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "StockItemResponse", description = "Giacenza di uno SKU")
public record StockItemResponse(
        String sku,
        String productName,
        @Schema(description = "Giacenza fisica") int onHand,
        @Schema(description = "Quantita' impegnata dalle prenotazioni") int allocated,
        @Schema(description = "onHand - allocated") int available,
        Instant createdAt,
        Instant updatedAt) {
}
