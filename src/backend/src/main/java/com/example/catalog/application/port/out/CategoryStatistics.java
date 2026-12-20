package com.example.catalog.application.port.out;

import java.math.BigDecimal;

/**
 * Aggregati dei prodotti di una categoria, calcolati dallo store.
 * Con categoria vuota i conteggi sono 0 e i prezzi null.
 */
public record CategoryStatistics(
        long productCount,
        long activeCount,
        BigDecimal averagePrice,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        long totalStock) {

    public static CategoryStatistics empty() {
        return new CategoryStatistics(0, 0, null, null, null, 0);
    }
}
