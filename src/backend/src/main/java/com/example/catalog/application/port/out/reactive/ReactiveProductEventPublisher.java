package com.example.catalog.application.port.out.reactive;

import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Uni;

/**
 * Versione reattiva di {@link com.example.catalog.application.port.out.ProductEventPublisher}.
 * Il chiamante la invoca dopo il commit; il Uni si completa quando il broker ha confermato.
 * Un invio fallito non fa fallire il Uni (il prodotto e' gia' salvato): viene solo loggato.
 */
public interface ReactiveProductEventPublisher {

    Uni<Void> publishCreated(Product product);
}
