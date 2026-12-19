package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.adapter.out.persistence.jpa.repository.ProductPanacheRepository;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.port.out.CategoryStatisticsReader;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

/**
 * Driven adapter: statistiche di categoria con una sola query HQL aggregata su PostgreSQL
 * (query e conversione in {@link CategoryStatisticsQuery}, condivise con l'adapter reattivo).
 * <p>
 * {@code @Transactional}: il metodo viene chiamato da un thread del {@code db-executor}, non da quello
 * della richiesta. La transazione (breve, di sola lettura di fatto) gli da' una sessione Hibernate propria,
 * senza dipendere dal contesto del chiamante. Se il chiamante ha gia' una transazione sullo stesso thread
 * (es. i test con {@code @TestTransaction}) vi partecipa.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class CategoryStatisticsPersistenceAdapter implements CategoryStatisticsReader {

    static final String STATISTICS_HQL = CategoryStatisticsQuery.HQL;

    private final ProductPanacheRepository panacheRepository;

    @Override
    @Transactional
    public CategoryStatistics statisticsFor(String category) {
        Object[] row = panacheRepository.getEntityManager()
                .createQuery(STATISTICS_HQL, Object[].class)
                .setParameter(CategoryStatisticsQuery.CATEGORY_PARAM, CategoryStatisticsQuery.categoryParam(category))
                .getSingleResult();
        return CategoryStatisticsQuery.toStatistics(row);
    }
}
