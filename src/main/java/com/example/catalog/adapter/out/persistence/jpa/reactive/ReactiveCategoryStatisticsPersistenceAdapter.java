package com.example.catalog.adapter.out.persistence.jpa.reactive;

import com.example.catalog.adapter.out.persistence.jpa.CategoryStatisticsQuery;
import com.example.catalog.adapter.out.persistence.jpa.reactive.repository.ReactiveProductPanacheRepository;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.port.out.reactive.ReactiveCategoryStatisticsReader;
import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

/**
 * Driven adapter reattivo delle statistiche di categoria: stessa HQL dell'adapter bloccante
 * ({@link CategoryStatisticsQuery}), eseguita sulla sessione reattiva. Nessun thread resta in attesa del database.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReactiveCategoryStatisticsPersistenceAdapter implements ReactiveCategoryStatisticsReader {

    private final ReactiveProductPanacheRepository panacheRepository;

    @Override
    @WithSession
    public Uni<CategoryStatistics> statisticsFor(String category) {
        return panacheRepository.getSession()
                .chain(session -> session.createSelectionQuery(CategoryStatisticsQuery.HQL, Object[].class)
                        .setParameter(CategoryStatisticsQuery.CATEGORY_PARAM, CategoryStatisticsQuery.categoryParam(category))
                        .getSingleResult())
                .map(CategoryStatisticsQuery::toStatistics);
    }
}
