package com.example.catalog.domain.reservation.event;

import com.example.catalog.domain.shared.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ReservationQuantityChanged(UUID reservationId, String sku, String customerCode,
                                         int previousQuantity, int newQuantity,
                                         Instant occurredAt) implements DomainEvent {

    /** Positivo: altra merce da impegnare. Negativo: merce da liberare. */
    public int delta() {
        return newQuantity - previousQuantity;
    }
}
