package com.example.catalog.application.pagination;

import java.util.Locale;

public enum SortDirection {
    ASC, DESC;

    public static SortDirection fromString(String value) {
        if (value == null || value.isBlank()) {
            return ASC;
        }
        return SortDirection.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
