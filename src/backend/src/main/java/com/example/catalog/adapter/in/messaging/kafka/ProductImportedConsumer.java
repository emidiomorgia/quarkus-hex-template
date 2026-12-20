package com.example.catalog.adapter.in.messaging.kafka;

import com.example.catalog.adapter.in.messaging.kafka.mapper.ProductMessageMapper;
import com.example.catalog.adapter.in.messaging.kafka.message.ProductImportedMessage;
import com.example.catalog.application.port.in.ImportProductUseCase;
import io.smallrye.common.annotation.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

/**
 * Driving adapter Kafka: e' il corrispettivo di {@code ProductResource} per i messaggi.
 * <p>
 * Valida il messaggio, lo traduce in command e chiama la port di ingresso. Nessuna logica applicativa qui.
 * Un'eccezione provoca il nack del messaggio, che con {@code failure-strategy=dead-letter-queue}
 * viene spostato sul topic DLQ e il consumo prosegue.
 * <p>
 * {@code @Blocking}: l'handler usa JDBC e JTA, quindi non puo' girare sull'event loop.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ProductImportedConsumer {

    private static final Logger LOG = Logger.getLogger(ProductImportedConsumer.class);

    private final ImportProductUseCase importProductUseCase;
    private final ProductMessageMapper mapper;
    private final Validator validator;

    @Incoming("product-imported")
    @Blocking
    public void consume(ProductImportedMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("Messaggio vuoto o non deserializzabile");
        }
        var violations = validator.validate(message);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Messaggio " + message.eventId() + " non valido", violations);
        }
        if (!ProductImportedMessage.EVENT_TYPE.equals(message.eventType())) {
            // Tipo non gestito (es. nuova versione del produttore): si ignora senza mandarlo in DLQ.
            LOG.warnf("Evento %s di tipo %s ignorato", message.eventId(), message.eventType());
            return;
        }
        importProductUseCase.handle(mapper.toCommand(message));
    }
}
