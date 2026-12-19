package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.adapter.out.persistence.jpa.repository.ProductPanacheRepository;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.port.out.CategoryStatisticsReader;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Driven adapter: statistiche di categoria con una sola query HQL aggregata su PostgreSQL.
 * <p>
 * {@code @Transactional}: il metodo viene chiamato da un thread del {@code db-executor}, non da quello
 * della richiesta. La transazione (breve, di sola lettura di fatto) gli da' una sessione Hibernate propria,
 * senza dipendere dal contesto del chiamante. Se il chiamante ha gia' una transazione sullo stesso thread
 * (es. i test con {@code @TestTransaction}) vi partecipa.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class CategoryStatisticsPersistenceAdapter implements CategoryStatisticsReader {

    static final String STATISTICS_HQL = """
            select count(p),
                   sum(case when p.active = true then 1 else 0 end),
                   avg(p.price),
                   min(p.price),
                   max(p.price),
                   sum(p.stock)
            from ProductEntity p
            where lower(p.category) = :category""";

    private final ProductPanacheRepository panacheRepository;

    @Override
    @Transactional
    public CategoryStatistics statisticsFor(String category) {
        Object[] row = panacheRepository.getEntityManager()
                .createQuery(STATISTICS_HQL, Object[].class)
                .setParameter("category", category.toLowerCase(Locale.ROOT))
                .getSingleResult();

        long count = toLong(row[0]);
        if (count == 0) {
            return CategoryStatistics.empty();
        }
        return new CategoryStatistics(
                count,
                toLong(row[1]),
                toPrice(row[2]),
                toPrice(row[3]),
                toPrice(row[4]),
                toLong(row[5]));
    }

    /** Gli aggregati SQL arrivano con tipi diversi (Long, Integer, Double, BigDecimal) o null. */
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
