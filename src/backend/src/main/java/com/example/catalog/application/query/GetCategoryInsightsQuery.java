package com.example.catalog.application.query;

/**
 * Insight di una categoria: statistiche lette dal database e simulazione della domanda.
 *
 * @param category    categoria (case-insensitive)
 * @param simulations numero di iterazioni Monte Carlo: piu' sono, piu' il calcolo pesa sulla CPU
 */
public record GetCategoryInsightsQuery(String category, int simulations) {
}
