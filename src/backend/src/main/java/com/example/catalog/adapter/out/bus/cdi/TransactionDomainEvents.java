package com.example.catalog.adapter.out.bus.cdi;

import com.example.catalog.application.cqs.DomainEventCollector;
import com.example.catalog.domain.shared.AggregateRoot;
import com.example.catalog.domain.shared.DomainEvent;
import jakarta.transaction.TransactionScoped;

import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Coda dei domain event della transazione corrente: un'istanza per transazione, condivisa dai thread che vi
 * partecipano e scartata con essa. Senza transazione attiva l'uso fallisce (ContextNotActiveException).
 */
@TransactionScoped
class TransactionDomainEvents implements DomainEventCollector {

    private final Queue<DomainEvent> pending = new ConcurrentLinkedQueue<>();

    @Override
    public void collectFrom(AggregateRoot aggregate) {
        pending.addAll(aggregate.pullDomainEvents());
    }

    Optional<DomainEvent> poll() {
        return Optional.ofNullable(pending.poll());
    }
}
