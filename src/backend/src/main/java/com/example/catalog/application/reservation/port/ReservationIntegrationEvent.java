package com.example.catalog.application.reservation.port;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration event: comunica agli altri microservizi l'esito complessivo dell'operazione sui due aggregati.
 *
 * @param quantity  quantita' prenotata; per una cancellazione, quantita' liberata
 * @param available disponibilita' dello SKU dopo l'operazione
 */
public record ReservationIntegrationEvent(Type type, UUID reservationId, String sku, String customerCode,
                                          int quantity, int available, Instant occurredAt) {

    public enum Type { CONFIRMED, CHANGED, CANCELLED }
}
