package com.example.catalog.application.simulation;

import java.math.BigDecimal;

/** Esito della simulazione della domanda giornaliera di una categoria. */
public record DemandSimulation(
        int iterations,
        BigDecimal expectedDailyDemand,
        BigDecimal standardDeviation,
        BigDecimal stockoutProbability) {
}
