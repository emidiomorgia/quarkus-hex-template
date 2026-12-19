package com.example.catalog.config;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import java.time.Clock;

/**
 * Fornisce il Clock all'application service: in produzione UTC di sistema,
 * negli unit test un Clock fisso.
 */
public class ClockProducer {

    @Produces
    @Singleton
    public Clock clock() {
        return Clock.systemUTC();
    }
}
