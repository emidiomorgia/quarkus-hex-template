package com.example.catalog.application.port.in.reactive;

import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.query.GetCategoryInsightsQuery;
import io.smallrye.mutiny.Uni;

/** Versione reattiva di {@link com.example.catalog.application.port.in.CategoryInsightsUseCase}. */
public interface ReactiveCategoryInsightsUseCase {

    Uni<CategoryInsightsResult> getInsights(GetCategoryInsightsQuery query);
}
