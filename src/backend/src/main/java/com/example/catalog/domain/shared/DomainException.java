package com.example.catalog.domain.shared;

import lombok.Getter;

/** Errore previsto dal dominio, con un codice stabile esposto anche dall'API. */
@Getter
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = code;
    }
}
