package com.example.catalog.application.simulation;

import jakarta.enterprise.context.ApplicationScoped;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.SplittableRandom;

/**
 * Simulazione Monte Carlo della domanda giornaliera: e' l'operazione CPU bound dello use case.
 * <p>
 * Solo aritmetica in memoria, nessun I/O: il tempo cresce linearmente con le iterazioni.
 * Per ogni iterazione:
 * <ol>
 *   <li>variabile normale standard con Box-Muller ({@code log}, {@code sqrt}, {@code cos});</li>
 *   <li>domanda lognormale attorno a una base che dipende dalla categoria;</li>
 *   <li>fattore stagionale settimanale ({@code sin}).</li>
 * </ol>
 * Media e deviazione standard con l'algoritmo di Welford (nessun array: memoria costante).
 * Il seed deriva dalla categoria, quindi a parita' di input il risultato e' sempre lo stesso.
 * Senza stato condiviso: thread-safe.
 */
@ApplicationScoped
public class MonteCarloDemandSimulator implements DemandSimulator {

    private static final double SIGMA = 0.25;
    /** Correzione della media lognormale: E[exp(SIGMA*Z - SIGMA^2/2)] = 1. */
    private static final double MEAN_CORRECTION = SIGMA * SIGMA / 2;
    private static final double WEEKLY_AMPLITUDE = 0.15;
    private static final double STOCKOUT_FACTOR = 1.5;

    @Override
    public DemandSimulation simulate(String category, int iterations) {
        if (iterations <= 0) {
            throw new IllegalArgumentException("iterations deve essere positivo");
        }
        long seed = category.toLowerCase(Locale.ROOT).hashCode();
        var random = new SplittableRandom(seed);
        double base = 50 + Math.floorMod(seed, 50);
        double stockoutThreshold = base * STOCKOUT_FACTOR;

        double mean = 0;
        double m2 = 0;
        long stockouts = 0;
        for (int i = 1; i <= iterations; i++) {
            double z = Math.sqrt(-2 * Math.log(1 - random.nextDouble())) * Math.cos(2 * Math.PI * random.nextDouble());
            double weekly = 1 + WEEKLY_AMPLITUDE * Math.sin(2 * Math.PI * (i % 7) / 7);
            double demand = base * Math.exp(SIGMA * z - MEAN_CORRECTION) * weekly;

            double delta = demand - mean;
            mean += delta / i;
            m2 += delta * (demand - mean);
            if (demand > stockoutThreshold) {
                stockouts++;
            }
        }
        double variance = iterations > 1 ? m2 / (iterations - 1) : 0;
        return new DemandSimulation(
                iterations,
                scale(mean, 2),
                scale(Math.sqrt(variance), 2),
                scale((double) stockouts / iterations, 4));
    }

    private static BigDecimal scale(double value, int decimals) {
        return BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP);
    }
}
