package com.example.catalog.application.query;

import com.example.catalog.application.pagination.SortDirection;

import java.math.BigDecimal;

public record SearchProductsQuery(
        String name,
        String category,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Boolean active,
        int page,
        int size,
        String sortBy,
        SortDirection direction) {
}
