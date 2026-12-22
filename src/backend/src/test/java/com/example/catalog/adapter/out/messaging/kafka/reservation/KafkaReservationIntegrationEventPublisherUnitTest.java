package com.example.catalog.adapter.out.messaging.kafka.reservation;

import com.example.catalog.application.reservation.port.ReservationIntegrationEvent;
import com.example.catalog.application.reservation.port.ReservationIntegrationEvent.Type;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaReservationIntegrationEventPublisherUnitTest {

    private static final UUID ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    Emitter<StockReservationMessage> emitter;
    @Mock
    TransactionSynchronizationRegistry txRegistry;
    @InjectMocks
    KafkaReservationIntegrationEventPublisher publisher;

    private static ReservationIntegrationEvent event(Type type) {
        return new ReservationIntegrationEvent(type, ID, "SKU-1", "C1", 5, 95, NOW);
    }

    private Synchronization publishInTransaction(Type type) {
        when(txRegistry.getTransactionStatus()).thenReturn(Status.STATUS_ACTIVE);
        publisher.publish(event(type));
        var captor = ArgumentCaptor.forClass(Synchronization.class);
        verify(txRegistry).registerInterposedSynchronization(captor.capture());
        return captor.getValue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void sends_only_after_commit_keyed_by_reservation_id() {
        var synchronization = publishInTransaction(Type.CONFIRMED);
        verify(emitter, never()).send(any(Message.class));

        synchronization.afterCompletion(Status.STATUS_COMMITTED);

        ArgumentCaptor<Message<StockReservationMessage>> captor = ArgumentCaptor.forClass(Message.class);
        verify(emitter).send(captor.capture());
        var payload = captor.getValue().getPayload();
        assertEquals("StockReservationConfirmed", payload.eventType());
        assertEquals(NOW, payload.occurredAt());
        assertEquals(new StockReservationMessage.Data(ID, "SKU-1", "C1", 5, 95), payload.data());
        var metadata = captor.getValue().getMetadata(OutgoingKafkaRecordMetadata.class).orElseThrow();
        assertEquals(ID.toString(), ((OutgoingKafkaRecordMetadata<String>) metadata).getKey());
    }

    @Test
    void does_not_send_on_rollback() {
        publishInTransaction(Type.CANCELLED).afterCompletion(Status.STATUS_ROLLEDBACK);
        verify(emitter, never()).send(any(Message.class));
    }

    @Test
    void requires_a_transaction() {
        when(txRegistry.getTransactionStatus()).thenReturn(Status.STATUS_NO_TRANSACTION);
        assertThrows(IllegalStateException.class, () -> publisher.publish(event(Type.CHANGED)));
    }
}
