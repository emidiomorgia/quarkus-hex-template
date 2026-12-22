package com.example.catalog.application.cqs;

import java.util.concurrent.CompletionStage;

/** Invia una query al suo handler, in modo asincrono e senza transazione. */
public interface QueryBus {

    <R> CompletionStage<R> dispatch(Query<R> query);
}
