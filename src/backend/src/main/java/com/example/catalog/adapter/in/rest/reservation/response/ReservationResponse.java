package com.example.catalog.adapter.in.rest.reservation.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "ReservationResponse", description = "Prenotazione di stock")
public record ReservationResponse(UUID id, String sku, String productName, String customerCode, int quantity,
                                  String note, Instant createdAt, Instant updatedAt) {
}
