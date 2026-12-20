package com.example.catalog.application.port.out;

import com.example.catalog.domain.model.Product;

/**
 * Port di uscita verso gli altri microservizi: pubblica integration event sui prodotti.
 * <p>
 * Livello 1 (no DDD): niente domain event. L'application service chiama la port direttamente
 * dopo il salvataggio. L'implementazione invia il messaggio solo se la transazione in corso
 * viene confermata (nessun evento per un salvataggio annullato).
 */
public interface ProductEventPublisher {

    /** Il prodotto e' stato creato e persistito (id e timestamp valorizzati). */
    void publishCreated(Product product);
}
