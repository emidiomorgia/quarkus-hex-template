package com.example.catalog.application.service.reactive;

import com.example.catalog.application.port.out.reactive.ReactiveTransactions;
import io.smallrye.mutiny.Uni;

import java.util.List;
import java.util.function.Supplier;

/**
 * Fake della port transazionale: esegue il lavoro cosi' com'e' e annota nel registro eventi condiviso
 * "commit" o "rollback" quando il Uni si completa o fallisce. Insieme a {@link RecordingReactiveProductEventPublisher}
 * permette di verificare che la pubblicazione avvenga dopo il commit.
 */
public class RecordingReactiveTransactions implements ReactiveTransactions {

    private final List<String> events;

    public RecordingReactiveTransactions(List<String> events) {
        this.events = events;
    }

    @Override
    public <T> Uni<T> inTransaction(Supplier<Uni<T>> work) {
        return Uni.createFrom().<T>deferred(work::get)
                .onItem().invoke(() -> events.add("commit"))
                .onFailure().invoke(() -> events.add("rollback"));
    }
}
