package com.example.catalog.application.port.in;

import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.query.GetCategoryInsightsQuery;

/**
 * Port di ingresso del terzo use case: aggrega due operazioni indipendenti eseguite in parallelo
 * (lettura delle statistiche dal database e simulazione CPU bound della domanda).
 */
public interface CategoryInsightsUseCase {

    CategoryInsightsResult getInsights(GetCategoryInsightsQuery query);
}
