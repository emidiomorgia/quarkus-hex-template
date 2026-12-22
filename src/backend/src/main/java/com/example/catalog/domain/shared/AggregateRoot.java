package com.example.catalog.domain.shared;

import java.util.ArrayList;
import java.util.List;

/**
 * Radice di aggregato: accumula i domain event generati dai propri metodi.
 * Chi salva l'aggregato li preleva con {@link #pullDomainEvents()} e li affida al bus.
 */
public abstract class AggregateRoot {

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    protected void registerEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    /** Restituisce gli eventi accumulati e li rimuove: ogni evento viene pubblicato una sola volta. */
    public List<DomainEvent> pullDomainEvents() {
        var pending = List.copyOf(domainEvents);
        domainEvents.clear();
        return pending;
    }
}
