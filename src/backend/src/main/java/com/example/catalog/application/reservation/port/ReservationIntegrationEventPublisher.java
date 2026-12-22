package com.example.catalog.application.reservation.port;

/**
 * Port di uscita verso gli altri microservizi. L'implementazione invia solo se la transazione in corso
 * viene confermata.
 */
public interface ReservationIntegrationEventPublisher {

    void publish(ReservationIntegrationEvent event);
}
