package com.example.catalog.application.cqs;

import com.example.catalog.domain.shared.AggregateRoot;

/**
 * Raccoglie i domain event degli aggregati salvati nella transazione corrente; il {@link CommandBus} li
 * consegna agli handler prima del commit. Lo chiamano i repository, cosi' un handler non puo' dimenticarsene.
 */
public interface DomainEventCollector {

    void collectFrom(AggregateRoot aggregate);
}
