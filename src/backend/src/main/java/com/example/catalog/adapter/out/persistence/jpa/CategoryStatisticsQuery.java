package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.application.port.out.CategoryStatistics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * HQL aggregata delle statistiche di categoria e conversione della riga risultato.
 * Condivisa dall'adapter bloccante (EntityManager) e da quello reattivo (Mutiny.Session).
 */
public final class CategoryStatisticsQuery {

    public static final String HQL = """
            select count(p),
                   sum(case when p.active = true then 1 else 0 end),
                   avg(p.price),
                   min(p.price),
                   max(p.price),
                   sum(p.stock)
            from ProductEntity p
            where lower(p.category) = :category""";

    public static final String CATEGORY_PARAM = "category";

    private CategoryStatisticsQuery() {
    }

    public static String categoryParam(String category) {
        return category.toLowerCase(Locale.ROOT);
    }

    /** Gli aggregati SQL arrivano con tipi diversi (Long, Integer, Double, BigDecimal) o null. */
    public static CategoryStatistics toStatistics(Object[] row) {
        long count = toLong(row[0]);
        if (count == 0) {
            return CategoryStatistics.empty();
        }
        return new CategoryStatistics(count, toLong(row[1]), toPrice(row[2]), toPrice(row[3]), toPrice(row[4]),
                toLong(row[5]));
    }

    private static long toLong(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    private static BigDecimal toPrice(Object value) {
        if (value == null) {
            return null;
        }
        BigDecimal decimal = value instanceof BigDecimal bd ? bd : new BigDecimal(value.toString());
        return decimal.setScale(2, RoundingMode.HALF_UP);
    }
}
