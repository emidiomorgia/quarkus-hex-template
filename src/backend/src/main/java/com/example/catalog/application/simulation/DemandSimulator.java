package com.example.catalog.application.simulation;

/**
 * Calcolo CPU bound della domanda simulata.
 * <p>
 * Interfaccia per poter sostituire il calcolo nei test dell'application service
 * (calcolo lento, in errore, sincronizzato con l'altro task).
 */
public interface DemandSimulator {

    DemandSimulation simulate(String category, int iterations);
}
