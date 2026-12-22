package com.example.catalog.adapter.out.bus.cdi;

import com.example.catalog.application.cqs.Query;
import com.example.catalog.application.cqs.QueryBus;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.CompletionStage;

/** Query bus in memoria sugli eventi CDI asincroni. Nessuna transazione: le query non scrivono. */
@ApplicationScoped
@RequiredArgsConstructor
class CdiQueryBus implements QueryBus {

    private final CdiMessageDispatcher dispatcher;

    @Override
    public <R> CompletionStage<R> dispatch(Query<R> query) {
        return CdiMessageDispatcher.unwrapFailure(dispatcher.send(query));
    }
}
