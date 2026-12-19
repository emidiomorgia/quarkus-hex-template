package com.example.catalog.adapter.out.messaging.kafka.reactive;

import com.example.catalog.adapter.out.messaging.kafka.mapper.ProductCreatedMessageMapper;
import com.example.catalog.adapter.out.messaging.kafka.message.ProductCreatedMessage;
import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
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
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test del publisher reattivo: MutinyEmitter mock, nessun broker. */
@ExtendWith(MockitoExtension.class)
class ReactiveKafkaProductEventPublisherUnitTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    MutinyEmitter<ProductCreatedMessage> emitter;

    private ReactiveKafkaProductEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new ReactiveKafkaProductEventPublisher(emitter,
                Mappers.getMapper(ProductCreatedMessageMapper.class), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Product product() {
        return new Product(1L, "SKU-1", "Mouse", null, "peripherals", BigDecimal.TEN, 1, true, NOW, NOW);
    }

    @Test
    @SuppressWarnings("unchecked")
    void sends_message_keyed_by_sku_and_completes_on_ack() {
        var acked = new AtomicBoolean();
        when(emitter.sendMessage(any(Message.class)))
                .thenReturn(Uni.createFrom().voidItem().invoke(() -> acked.set(true)));

        publisher.publishCreated(product())
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .awaitItem();

        ArgumentCaptor<Message<ProductCreatedMessage>> captor = ArgumentCaptor.forClass(Message.class);
        verify(emitter).sendMessage(captor.capture());
        var message = captor.getValue();
        assertEquals(ProductCreatedMessage.EVENT_TYPE, message.getPayload().eventType());
        assertEquals(NOW, message.getPayload().occurredAt());
        assertEquals(1L, message.getPayload().data().id());
        var metadata = message.getMetadata(OutgoingKafkaRecordMetadata.class).orElseThrow();
        assertEquals("SKU-1", ((OutgoingKafkaRecordMetadata<String>) metadata).getKey());
        assertTrue(acked.get());
    }

    @Test
    @SuppressWarnings("unchecked")
    void is_lazy_until_subscription() {
        var sent = new AtomicBoolean();
        when(emitter.sendMessage(any(Message.class)))
                .thenReturn(Uni.createFrom().voidItem().invoke(() -> sent.set(true)));

        var pending = publisher.publishCreated(product());
        assertFalse(sent.get());

        pending.await().indefinitely();
        assertTrue(sent.get());
    }

    @Test
    @SuppressWarnings("unchecked")
    void broker_failure_is_logged_and_recovered() {
        when(emitter.sendMessage(any(Message.class)))
                .thenReturn(Uni.createFrom().failure(new IllegalStateException("broker down")));

        publisher.publishCreated(product())
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .awaitItem()
                .assertCompleted();
    }
}
