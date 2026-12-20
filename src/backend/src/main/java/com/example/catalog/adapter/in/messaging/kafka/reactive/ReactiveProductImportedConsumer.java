package com.example.catalog.adapter.in.messaging.kafka.reactive;

import com.example.catalog.adapter.in.messaging.kafka.mapper.ProductMessageMapper;
import com.example.catalog.adapter.in.messaging.kafka.message.ProductImportedMessage;
import com.example.catalog.application.port.in.reactive.ReactiveImportProductUseCase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

/**
 * Versione reattiva di {@link com.example.catalog.adapter.in.messaging.kafka.ProductImportedConsumer}.
 * <p>
 * Il metodo restituisce un {@link Uni}: SmallRye lo invoca sull'event loop (contesto Vert.x, quello che serve a
 * Hibernate Reactive), fa l'ack quando il Uni si completa e il nack (quindi DLQ) quando fallisce.
 * Niente {@code @Blocking}: tutto il lavoro a valle e' non bloccante. Gli errori si restituiscono come
 * {@code Uni} fallito invece di lanciarli.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReactiveProductImportedConsumer {

    private static final Logger LOG = Logger.getLogger(ReactiveProductImportedConsumer.class);

    private final ReactiveImportProductUseCase importProductUseCase;
    private final ProductMessageMapper mapper;
    private final Validator validator;

    @Incoming("product-imported-reactive")
    public Uni<Void> consume(ProductImportedMessage message) {
        if (message == null) {
            return Uni.createFrom().failure(new IllegalArgumentException("Messaggio vuoto o non deserializzabile"));
        }
        var violations = validator.validate(message);
        if (!violations.isEmpty()) {
            return Uni.createFrom().failure(
                    new ConstraintViolationException("Messaggio " + message.eventId() + " non valido", violations));
        }
        if (!ProductImportedMessage.EVENT_TYPE.equals(message.eventType())) {
            LOG.warnf("Evento %s di tipo %s ignorato", message.eventId(), message.eventType());
            return Uni.createFrom().voidItem();
        }
        return importProductUseCase.handle(mapper.toCommand(message));
    }
}
