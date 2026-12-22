package com.example.catalog.adapter.out.bus.cdi;

import com.example.catalog.domain.shared.DomainException;
import io.quarkus.arc.AsyncObserverExceptionHandler;
import jakarta.enterprise.inject.spi.EventContext;
import jakarta.enterprise.inject.spi.ObserverMethod;
import jakarta.inject.Singleton;
import org.jboss.logging.Logger;

/**
 * Log delle eccezioni degli observer asincroni. L'eccezione arriva comunque al chiamante del bus: le regole di
 * dominio violate sono esiti previsti, quindi non vanno registrate come ERROR.
 */
@Singleton
class BusExceptionHandler implements AsyncObserverExceptionHandler {

    private static final Logger LOG = Logger.getLogger(BusExceptionHandler.class);

    @Override
    public void handle(Throwable failure, ObserverMethod<?> observer, EventContext<?> context) {
        String event = context.getEvent().getClass().getSimpleName();
        if (failure instanceof DomainException domainException) {
            LOG.debugf("%s rifiutato: %s (%s)", event, domainException.getMessage(), domainException.getCode());
        } else {
            LOG.errorf(failure, "Errore nella gestione di %s", event);
        }
    }
}
