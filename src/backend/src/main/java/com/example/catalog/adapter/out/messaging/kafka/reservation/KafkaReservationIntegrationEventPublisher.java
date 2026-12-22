package com.example.catalog.adapter.out.messaging.kafka.reservation;

import com.example.catalog.application.reservation.port.ReservationIntegrationEvent;
import com.example.catalog.application.reservation.port.ReservationIntegrationEventPublisher;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.jboss.logging.Logger;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Driven adapter Kafka: invia l'integration event solo dopo il commit della transazione che ha aggiornato i due
 * aggregati. Fuori da una transazione rifiuta l'evento: non ci sarebbe un esito da comunicare.
 * <p>
 * Limite noto (niente outbox): se il broker non e' raggiungibile dopo il commit l'evento si perde e resta solo
 * il log dell'errore. Per una garanzia at-least-once serve il transactional outbox.
 */
@ApplicationScoped
public class KafkaReservationIntegrationEventPublisher implements ReservationIntegrationEventPublisher {

    private static final Logger LOG = Logger.getLogger(KafkaReservationIntegrationEventPublisher.class);

    private final Emitter<StockReservationMessage> emitter;
    private final TransactionSynchronizationRegistry txRegistry;

    @Inject
    public KafkaReservationIntegrationEventPublisher(
            @Channel("stock-reservation") Emitter<StockReservationMessage> emitter,
            TransactionSynchronizationRegistry txRegistry) {
        this.emitter = emitter;
        this.txRegistry = txRegistry;
    }

    @Override
    public void publish(ReservationIntegrationEvent event) {
        if (txRegistry.getTransactionStatus() != Status.STATUS_ACTIVE) {
            throw new IllegalStateException("Integration events require an active transaction");
        }
        var payload = toMessage(event);
        txRegistry.registerInterposedSynchronization(new Synchronization() {
            @Override
            public void beforeCompletion() {
            }

            @Override
            public void afterCompletion(int status) {
                if (status == Status.STATUS_COMMITTED) {
                    send(payload);
                }
            }
        });
    }

    private static StockReservationMessage toMessage(ReservationIntegrationEvent event) {
        String eventType = switch (event.type()) {
            case CONFIRMED -> "StockReservationConfirmed";
            case CHANGED -> "StockReservationChanged";
            case CANCELLED -> "StockReservationCancelled";
        };
        return new StockReservationMessage(UUID.randomUUID(), eventType, event.occurredAt(),
                new StockReservationMessage.Data(event.reservationId(), event.sku(), event.customerCode(),
                        event.quantity(), event.available()));
    }

    private void send(StockReservationMessage payload) {
        // Chiave = id prenotazione: gli eventi della stessa prenotazione restano ordinati nella stessa partizione.
        String key = payload.data().reservationId().toString();
        Message<StockReservationMessage> message = Message.of(payload)
                .addMetadata(OutgoingKafkaRecordMetadata.<String>builder().withKey(key).build())
                .withNack(failure -> {
                    LOG.errorf(failure, "Invio di %s %s (prenotazione %s) fallito: evento perso",
                            payload.eventType(), payload.eventId(), key);
                    return CompletableFuture.completedFuture(null);
                });
        emitter.send(message);
    }
}
