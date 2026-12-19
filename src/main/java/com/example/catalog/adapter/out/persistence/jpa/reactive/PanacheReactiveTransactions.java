package com.example.catalog.adapter.out.persistence.jpa.reactive;

import com.example.catalog.application.port.out.reactive.ReactiveTransactions;
import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.function.Supplier;

/**
 * Implementazione della port {@link ReactiveTransactions} con Hibernate Reactive Panache.
 * {@code Panache.withTransaction} apre (o riusa) la sessione reattiva, esegue il lavoro, fa commit quando il Uni
 * si completa e rollback se fallisce. Il Uni restituito emette solo dopo il commit.
 */
@ApplicationScoped
public class PanacheReactiveTransactions implements ReactiveTransactions {

    @Override
    public <T> Uni<T> inTransaction(Supplier<Uni<T>> work) {
        return Panache.withTransaction(work);
    }
}
