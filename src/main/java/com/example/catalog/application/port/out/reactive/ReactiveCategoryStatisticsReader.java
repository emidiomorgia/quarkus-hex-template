package com.example.catalog.application.port.out.reactive;

import com.example.catalog.application.port.out.CategoryStatistics;
import io.smallrye.mutiny.Uni;

/** Versione reattiva di {@link com.example.catalog.application.port.out.CategoryStatisticsReader}. */
public interface ReactiveCategoryStatisticsReader {

    Uni<CategoryStatistics> statisticsFor(String category);
}
