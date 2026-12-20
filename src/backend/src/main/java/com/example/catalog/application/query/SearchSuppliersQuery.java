package com.example.catalog.application.query;

import com.example.catalog.application.pagination.SortDirection;

public record SearchSuppliersQuery(
        String name,
        String country,
        String category,
        Boolean active,
        int page,
        int size,
        String sortBy,
        SortDirection direction) {
}
