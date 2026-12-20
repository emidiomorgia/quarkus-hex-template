package com.example.catalog.adapter.out.messaging.kafka.reactive;

import com.example.catalog.adapter.out.messaging.kafka.mapper.ProductCreatedMessageMapper;
import com.example.catalog.adapter.out.messaging.kafka.message.ProductCreatedMessage;
import com.example.catalog.application.port.out.reactive.ReactiveProductEventPublisher;
import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Uni;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.jboss.logging.Logger;

import java.time.Clock;
import java.util.UUID;

/**
 * Versione reattiva di {@link com.example.catalog.adapter.out.messaging.kafka.KafkaProductEventPublisher}.
 * <p>
 * Niente {@code Synchronization} JTA: il service chiama questa port dopo il Uni della transazione, quindi a commit
 * avvenuto. {@link MutinyEmitter#sendMessage} restituisce un Uni che si completa all'ack del broker: la risposta HTTP
 * attende la conferma di Kafka. Un invio fallito viene loggato e recuperato: il prodotto e' gia' salvato e far
 * fallire la richiesta sarebbe fuorviante (stesso limite dello stack bloccante, senza outbox).
 */
@ApplicationScoped
public class ReactiveKafkaProductEventPublisher implements ReactiveProductEventPublisher {

    private static final Logger LOG = Logger.getLogger(ReactiveKafkaProductEventPublisher.class);

    private final MutinyEmitter<ProductCreatedMessage> emitter;
    private final ProductCreatedMessageMapper mapper;
    private final Clock clock;

    @Inject
    public ReactiveKafkaProductEventPublisher(@Channel("product-created-reactive") MutinyEmitter<ProductCreatedMessage> emitter,
                                              ProductCreatedMessageMapper mapper,
                                              Clock clock) {
        this.emitter = emitter;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public Uni<Void> publishCreated(Product product) {
        ProductCreatedMessage payload = mapper.toMessage(product, UUID.randomUUID(), clock.instant());
        var metadata = OutgoingKafkaRecordMetadata.<String>builder().withKey(payload.data().sku()).build();

        return emitter.sendMessage(Message.of(payload).addMetadata(metadata))
                .onFailure().recoverWithItem(failure -> {
                    LOG.errorf(failure, "Invio di %s %s (SKU %s) fallito: evento perso",
                            payload.eventType(), payload.eventId(), payload.data().sku());
                    return null;
                });
    }
}
