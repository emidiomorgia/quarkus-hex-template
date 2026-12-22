package com.example.catalog.domain.reservation.event;

import com.example.catalog.domain.shared.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ReservationCancelled(UUID reservationId, String sku, String customerCode, int quantity,
                                   Instant occurredAt) implements DomainEvent {
}
