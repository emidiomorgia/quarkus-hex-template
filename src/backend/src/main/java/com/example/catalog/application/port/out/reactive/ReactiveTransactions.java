package com.example.catalog.application.port.out.reactive;

import io.smallrye.mutiny.Uni;

import java.util.function.Supplier;

/**
 * Confine transazionale reattivo, esposto come port.
 * <p>
 * Nello stack bloccante la transazione e' {@code @Transactional} legata al thread. In quello reattivo non c'e'
 * un thread da cui dipendere: la transazione racchiude un {@link Uni}, che si completa solo dopo il commit
 * (o fallisce dopo il rollback). Tutto cio' che si concatena <em>dopo</em> il Uni restituito avviene quindi
 * a transazione confermata: e' cosi' che si pubblicano gli integration event senza {@code Synchronization}.
 */
public interface ReactiveTransactions {

    <T> Uni<T> inTransaction(Supplier<Uni<T>> work);
}
