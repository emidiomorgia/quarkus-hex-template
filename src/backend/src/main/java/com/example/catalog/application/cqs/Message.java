package com.example.catalog.application.cqs;

/**
 * Messaggio inviato a un bus e gestito da un solo handler.
 * <p>
 * Un evento CDI non restituisce valori: il messaggio porta con se' la risposta, che l'handler imposta con
 * {@link #reply(Object)} e il bus legge quando la consegna asincrona e' terminata.
 *
 * @param <R> tipo della risposta
 */
public abstract sealed class Message<R> permits Command, Query {

    // volatile: scritti dal thread dell'handler, letti da quello che completa la consegna
    private volatile R response;
    private volatile boolean handled;

    /** Chiamato dall'handler al termine; {@code null} per i messaggi senza risultato. */
    public final void reply(R response) {
        if (handled) {
            throw new IllegalStateException(getClass().getSimpleName() + " has more than one handler");
        }
        this.response = response;
        this.handled = true;
    }

    public final boolean isHandled() {
        return handled;
    }

    public final R response() {
        return response;
    }
}
