package com.example.catalog.application.dto;

import java.math.BigDecimal;

/** DTO di uscita dello use case Category insights: i due risultati aggregati e i tempi di esecuzione. */
public record CategoryInsightsResult(
        String category,
        Statistics statistics,
        Simulation demandSimulation,
        Timings timings) {

    public record Statistics(
            long productCount,
            long activeCount,
            BigDecimal averagePrice,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            long totalStock) {
    }

    public record Simulation(
            int iterations,
            BigDecimal expectedDailyDemand,
            BigDecimal standardDeviation,
            BigDecimal stockoutProbability) {
    }

    /**
     * Durata di ciascun task e dell'intera attesa. In parallelo {@code totalMillis} e' vicino
     * al maggiore dei due tempi; in sequenza sarebbe la loro somma.
     */
    public record Timings(long statisticsMillis, long simulationMillis, long totalMillis) {
    }
}
