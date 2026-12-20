package com.example.catalog.adapter.in.rest.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(name = "CategoryInsightsResponse",
        description = "Statistiche lette dal database e simulazione della domanda, calcolate in parallelo")
public record CategoryInsightsResponse(
        @Schema(example = "peripherals") String category,
        Statistics statistics,
        DemandSimulation demandSimulation,
        Timings timings) {

    @Schema(name = "CategoryStatistics", description = "Aggregati dei prodotti della categoria (prezzi null se vuota)")
    public record Statistics(
            @Schema(example = "12") long productCount,
            @Schema(example = "10") long activeCount,
            @Schema(example = "42.50") BigDecimal averagePrice,
            @Schema(example = "4.90") BigDecimal minPrice,
            @Schema(example = "199.00") BigDecimal maxPrice,
            @Schema(example = "340") long totalStock) {
    }

    @Schema(name = "DemandSimulation", description = "Esito della simulazione Monte Carlo della domanda giornaliera")
    public record DemandSimulation(
            @Schema(example = "1000000") int iterations,
            @Schema(example = "73.02") BigDecimal expectedDailyDemand,
            @Schema(example = "19.44") BigDecimal standardDeviation,
            @Schema(example = "0.0617") BigDecimal stockoutProbability) {
    }

    @Schema(name = "InsightsTimings", description = "Durata dei due task e dell'attesa complessiva, in millisecondi")
    public record Timings(
            @Schema(example = "8") long statisticsMillis,
            @Schema(example = "95") long simulationMillis,
            @Schema(example = "96") long totalMillis) {
    }
}
