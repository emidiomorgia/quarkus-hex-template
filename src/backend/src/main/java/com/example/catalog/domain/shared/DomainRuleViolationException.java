package com.example.catalog.domain.shared;

/** Richiesta ben formata ma contraria a una regola di dominio (422 nell'API). */
public abstract class DomainRuleViolationException extends DomainException {

    protected DomainRuleViolationException(String code, String message) {
        super(code, message);
    }
}
