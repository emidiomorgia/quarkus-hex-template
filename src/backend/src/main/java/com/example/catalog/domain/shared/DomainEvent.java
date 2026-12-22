package com.example.catalog.domain.shared;

import java.time.Instant;

/** Fatto accaduto nel dominio. Resta interno al microservizio: verso l'esterno escono integration event. */
public interface DomainEvent {

    Instant occurredAt();
}
