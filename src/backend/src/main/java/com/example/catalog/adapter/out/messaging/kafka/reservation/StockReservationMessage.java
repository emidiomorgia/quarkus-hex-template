package com.example.catalog.adapter.out.messaging.kafka.reservation;

import java.time.Instant;
import java.util.UUID;

/**
 * Contratto dell'integration event in uscita (topic {@code catalog.stock-reservation.v1}, chiave = id prenotazione).
 * {@code eventType}: StockReservationConfirmed, StockReservationChanged, StockReservationCancelled.
 */
public record StockReservationMessage(UUID eventId, String eventType, Instant occurredAt, Data data) {

    public record Data(UUID reservationId, String sku, String customerCode, int quantity, int available) {
    }
}
