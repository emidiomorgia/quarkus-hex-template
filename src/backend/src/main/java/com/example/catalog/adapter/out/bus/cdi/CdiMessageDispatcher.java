package com.example.catalog.adapter.out.bus.cdi;

import com.example.catalog.application.cqs.Message;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.NotificationOptions;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.eclipse.microprofile.context.ThreadContext;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;

/**
 * Consegna asincrona con gli eventi CDI ({@code fireAsync} / {@code @ObservesAsync}).
 * <p>
 * L'observer gira su un altro thread. Il {@link ManagedExecutor}, al posto dell'executor predefinito, propaga il
 * contesto del chiamante, compresa la transazione JTA: e' cio' che permette a observer asincroni di lavorare
 * nella stessa transazione.
 */
@ApplicationScoped
@RequiredArgsConstructor
class CdiMessageDispatcher {

    private final Event<Object> events;
    private final ManagedExecutor executor;
    private final ThreadContext threadContext;

    /** Consegna l'evento; anche i passi concatenati allo stage ricevono il contesto del chiamante. */
    CompletionStage<Object> fire(Object event) {
        return threadContext.withContextCapture(
                events.fireAsync(event, NotificationOptions.ofExecutor(executor)));
    }

    /** Consegna il messaggio e ne restituisce la risposta. */
    <R> CompletionStage<R> send(Message<R> message) {
        return fire(message).thenApply(delivered -> {
            if (!message.isHandled()) {
                throw new IllegalStateException("No handler for " + message.getClass().getSimpleName());
            }
            return message.response();
        });
    }

    /** Stesso esito, ma in caso di errore con l'eccezione lanciata dall'handler e non con i suoi contenitori. */
    static <R> CompletionStage<R> unwrapFailure(CompletionStage<R> stage) {
        var result = new CompletableFuture<R>();
        stage.whenComplete((value, failure) -> {
            if (failure == null) {
                result.complete(value);
            } else {
                result.completeExceptionally(rootFailure(failure));
            }
        });
        return result;
    }

    /** CDI raccoglie le eccezioni degli observer come causa (una) o come suppressed (piu' di una). */
    private static Throwable rootFailure(Throwable failure) {
        Throwable current = failure;
        while (current instanceof CompletionException) {
            if (current.getCause() != null) {
                current = current.getCause();
            } else if (current.getSuppressed().length > 0) {
                current = current.getSuppressed()[0];
            } else {
                break;
            }
        }
        return current;
    }
}
