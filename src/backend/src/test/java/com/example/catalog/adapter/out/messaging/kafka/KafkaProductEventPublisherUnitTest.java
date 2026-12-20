package com.example.catalog.adapter.out.messaging.kafka;

import com.example.catalog.adapter.out.messaging.kafka.mapper.ProductCreatedMessageMapper;
import com.example.catalog.adapter.out.messaging.kafka.message.ProductCreatedMessage;
import com.example.catalog.domain.model.Product;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test del publisher: Emitter e registry JTA mock, nessun broker ne' transaction manager. */
@ExtendWith(MockitoExtension.class)
class KafkaProductEventPublisherUnitTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    Emitter<ProductCreatedMessage> emitter;
    @Mock
    TransactionSynchronizationRegistry txRegistry;

    private KafkaProductEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new KafkaProductEventPublisher(emitter, txRegistry,
                Mappers.getMapper(ProductCreatedMessageMapper.class), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Product product() {
        return new Product(1L, "SKU-1", "Mouse", null, "peripherals", BigDecimal.TEN, 1, true, NOW, NOW);
    }

    private Synchronization registeredSynchronization() {
        var captor = ArgumentCaptor.forClass(Synchronization.class);
        verify(txRegistry).registerInterposedSynchronization(captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private Message<ProductCreatedMessage> sentMessage() {
        ArgumentCaptor<Message<ProductCreatedMessage>> captor = ArgumentCaptor.forClass(Message.class);
        verify(emitter).send(captor.capture());
        return captor.getValue();
    }

    @Test
    void sends_only_after_commit_when_transaction_is_active() {
        when(txRegistry.getTransactionStatus()).thenReturn(Status.STATUS_ACTIVE);

        publisher.publishCreated(product());
        verify(emitter, never()).send(any(Message.class));

        registeredSynchronization().afterCompletion(Status.STATUS_COMMITTED);
        assertEquals("SKU-1", sentMessage().getPayload().data().sku());
    }

    @Test
    void does_not_send_on_rollback() {
        when(txRegistry.getTransactionStatus()).thenReturn(Status.STATUS_ACTIVE);

        publisher.publishCreated(product());
        registeredSynchronization().afterCompletion(Status.STATUS_ROLLEDBACK);

        verify(emitter, never()).send(any(Message.class));
    }

    @Test
    void sends_immediately_without_transaction() {
        when(txRegistry.getTransactionStatus()).thenReturn(Status.STATUS_NO_TRANSACTION);

        publisher.publishCreated(product());

        verify(txRegistry, never()).registerInterposedSynchronization(any());
        var payload = sentMessage().getPayload();
        assertEquals(ProductCreatedMessage.EVENT_TYPE, payload.eventType());
        assertEquals(NOW, payload.occurredAt());
        assertNotNull(payload.eventId());
        assertEquals(1L, payload.data().id());
    }

    @Test
    @SuppressWarnings("unchecked")
    void uses_sku_as_record_key() {
        when(txRegistry.getTransactionStatus()).thenReturn(Status.STATUS_NO_TRANSACTION);

        publisher.publishCreated(product());

        var metadata = sentMessage().getMetadata(OutgoingKafkaRecordMetadata.class).orElseThrow();
        assertEquals("SKU-1", ((OutgoingKafkaRecordMetadata<String>) metadata).getKey());
    }
}
