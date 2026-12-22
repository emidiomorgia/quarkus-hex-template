package com.example.catalog.adapter.out.bus.cdi;

import com.example.catalog.application.cqs.Command;
import com.example.catalog.application.cqs.CommandBus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Command bus in memoria sugli eventi CDI asincroni, con una sola transazione per command.
 * <p>
 * {@code @Transactional} su un metodo che restituisce {@link CompletionStage}: Quarkus apre la transazione, la
 * stacca dal thread chiamante e la chiude (commit o rollback) solo quando lo stage si completa.
 * <p>
 * Command e domain event sono consegnati uno dopo l'altro, mai in parallelo: condividono la sessione Hibernate,
 * che non e' thread-safe. Nessun thread resta bloccato in attesa.
 */
@ApplicationScoped
@RequiredArgsConstructor
class CdiCommandBus implements CommandBus {

    private final CdiMessageDispatcher dispatcher;
    private final TransactionDomainEvents domainEvents;

    @Override
    @Transactional(rollbackOn = Exception.class)
    public <R> CompletionStage<R> dispatch(Command<R> command) {
        CompletionStage<R> stage = dispatcher.send(command)
                .thenCompose(response -> deliverDomainEvents().thenApply(done -> response));
        return CdiMessageDispatcher.unwrapFailure(stage);
    }

    /** Consegna gli eventi in coda, compresi quelli che gli handler aggiungono salvando altri aggregati. */
    private CompletionStage<Void> deliverDomainEvents() {
        return domainEvents.poll()
                .map(event -> dispatcher.fire(event).thenCompose(delivered -> deliverDomainEvents()))
                .orElseGet(() -> CompletableFuture.completedFuture(null));
    }
}
