package com.example.catalog.domain.shared;

/** L'aggregato e' stato modificato da un'altra transazione dopo la lettura: l'operazione si puo' ripetere. */
public class ConcurrentUpdateException extends DomainException {

    public ConcurrentUpdateException(String aggregate, Object id) {
        super("CONCURRENT_UPDATE", aggregate + " " + id + " was modified by another request, please retry");
    }
}
