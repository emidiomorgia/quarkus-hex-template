package com.example.catalog.application.reservation.view;

import java.time.Instant;
import java.util.UUID;

/** Modello di lettura: unisce dati dei due aggregati, cosa che il modello di scrittura non fa. */
public record ReservationView(UUID id, String sku, String productName, String customerCode, int quantity,
                              String note, Instant createdAt, Instant updatedAt) {
}
