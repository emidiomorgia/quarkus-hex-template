package com.example.catalog.adapter.out.messaging.kafka;

import com.example.catalog.adapter.out.messaging.kafka.mapper.ProductCreatedMessageMapper;
import com.example.catalog.adapter.out.messaging.kafka.message.ProductCreatedMessage;
import com.example.catalog.application.port.out.ProductEventPublisher;
import com.example.catalog.domain.model.Product;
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

import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Driven adapter Kafka: implementa {@link ProductEventPublisher}.
 * <p>
 * Invio diretto dopo il commit: se c'e' una transazione JTA attiva il messaggio parte solo in
 * {@code afterCompletion} con esito COMMITTED; un rollback (es. SKU duplicato a livello di vincolo)
 * non emette nulla. Senza transazione il messaggio parte subito.
 * <p>
 * Limite noto (niente outbox): se il broker non e' raggiungibile dopo il commit l'evento si perde
 * e resta solo il log dell'errore. Per una garanzia at-least-once serve il transactional outbox.
 */
@ApplicationScoped
public class KafkaProductEventPublisher implements ProductEventPublisher {

    private static final Logger LOG = Logger.getLogger(KafkaProductEventPublisher.class);

    private final Emitter<ProductCreatedMessage> emitter;
    private final TransactionSynchronizationRegistry txRegistry;
    private final ProductCreatedMessageMapper mapper;
    private final Clock clock;

    @Inject
    public KafkaProductEventPublisher(@Channel("product-created") Emitter<ProductCreatedMessage> emitter,
                                      TransactionSynchronizationRegistry txRegistry,
                                      ProductCreatedMessageMapper mapper,
                                      Clock clock) {
        this.emitter = emitter;
        this.txRegistry = txRegistry;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public void publishCreated(Product product) {
        // Il messaggio si costruisce subito: dopo il commit il Product potrebbe essere gia' cambiato.
        ProductCreatedMessage payload = mapper.toMessage(product, UUID.randomUUID(), clock.instant());

        if (txRegistry.getTransactionStatus() == Status.STATUS_ACTIVE) {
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
        } else {
            send(payload);
        }
    }

    private void send(ProductCreatedMessage payload) {
        // Chiave = SKU: tutti gli eventi dello stesso prodotto finiscono nella stessa partizione (ordinati).
        var metadata = OutgoingKafkaRecordMetadata.<String>builder().withKey(payload.data().sku()).build();
        Message<ProductCreatedMessage> message = Message.of(payload)
                .addMetadata(metadata)
                .withNack(failure -> {
                    LOG.errorf(failure, "Invio di %s %s (SKU %s) fallito: evento perso",
                            payload.eventType(), payload.eventId(), payload.data().sku());
                    return CompletableFuture.completedFuture(null);
                });
        emitter.send(message);
    }
}
