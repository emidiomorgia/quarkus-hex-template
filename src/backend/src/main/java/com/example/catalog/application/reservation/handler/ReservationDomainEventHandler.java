package com.example.catalog.application.reservation.handler;

import com.example.catalog.application.reservation.port.ReservationIntegrationEvent;
import com.example.catalog.application.reservation.port.ReservationIntegrationEvent.Type;
import com.example.catalog.application.reservation.port.ReservationIntegrationEventPublisher;
import com.example.catalog.domain.reservation.StockItem;
import com.example.catalog.domain.reservation.StockItemRepository;
import com.example.catalog.domain.reservation.event.ReservationCancelled;
import com.example.catalog.domain.reservation.event.ReservationPlaced;
import com.example.catalog.domain.reservation.event.ReservationQuantityChanged;
import com.example.catalog.domain.reservation.exception.StockItemNotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.ObservesAsync;
import lombok.RequiredArgsConstructor;

/**
 * Application service, lato domain event: quando una prenotazione cambia aggiorna il secondo aggregato
 * ({@link StockItem}) e prepara l'integration event.
 * <p>
 * Gira nella stessa transazione del command che ha salvato la prenotazione: se la merce non basta,
 * l'eccezione annulla anche la prenotazione e non parte nessun messaggio.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReservationDomainEventHandler {

    private final StockItemRepository stockItems;
    private final ReservationIntegrationEventPublisher integrationEvents;

    public void on(@ObservesAsync ReservationPlaced event) {
        var stockItem = load(event.sku());
        stockItem.allocate(event.quantity(), event.occurredAt());
        stockItems.save(stockItem);
        integrationEvents.publish(new ReservationIntegrationEvent(Type.CONFIRMED, event.reservationId(),
                event.sku(), event.customerCode(), event.quantity(), stockItem.available(), event.occurredAt()));
    }

    public void on(@ObservesAsync ReservationQuantityChanged event) {
        var stockItem = load(event.sku());
        if (event.delta() > 0) {
            stockItem.allocate(event.delta(), event.occurredAt());
        } else {
            stockItem.release(-event.delta(), event.occurredAt());
        }
        stockItems.save(stockItem);
        integrationEvents.publish(new ReservationIntegrationEvent(Type.CHANGED, event.reservationId(),
                event.sku(), event.customerCode(), event.newQuantity(), stockItem.available(), event.occurredAt()));
    }

    public void on(@ObservesAsync ReservationCancelled event) {
        var stockItem = load(event.sku());
        stockItem.release(event.quantity(), event.occurredAt());
        stockItems.save(stockItem);
        integrationEvents.publish(new ReservationIntegrationEvent(Type.CANCELLED, event.reservationId(),
                event.sku(), event.customerCode(), event.quantity(), stockItem.available(), event.occurredAt()));
    }

    private StockItem load(String sku) {
        return stockItems.findBySku(sku).orElseThrow(() -> new StockItemNotFoundException(sku));
    }
}
