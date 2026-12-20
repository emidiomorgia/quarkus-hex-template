package com.example.catalog.application.exception;

import lombok.Getter;

import java.time.Duration;

/**
 * Le operazioni parallele dello use case Category insights non sono terminate entro il timeout.
 * Eccezione applicativa (non di dominio): riguarda l'esecuzione, non le regole del catalogo.
 */
@Getter
public class InsightsTimeoutException extends RuntimeException {

    private final String category;
    private final Duration timeout;

    public InsightsTimeoutException(String category, Duration timeout) {
        super("Insight della categoria '" + category + "' non calcolati entro " + timeout.toMillis() + " ms");
        this.category = category;
        this.timeout = timeout;
    }
}
