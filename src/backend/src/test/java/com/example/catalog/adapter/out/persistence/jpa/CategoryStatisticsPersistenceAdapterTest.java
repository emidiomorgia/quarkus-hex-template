package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.domain.model.Product;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Test della query aggregata contro PostgreSQL reale (Dev Services): tipi restituiti dagli aggregati,
 * case-insensitive e categoria vuota. Stesso isolamento di {@code ProductPersistenceAdapterTest}:
 * transazione annullata a fine test e categoria univoca.
 */
@QuarkusTest
@TestTransaction
@Tag("database")
class CategoryStatisticsPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    @Inject
    CategoryStatisticsPersistenceAdapter adapter;

    @Inject
    ProductPersistenceAdapter productAdapter;

    private String category;

    @BeforeEach
    void setUp() {
        category = "Cat-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private void save(String price, int stock, boolean active) {
        productAdapter.save(new Product(null, "SKU-" + UUID.randomUUID().toString().substring(0, 8), "p", null,
                category, new BigDecimal(price), stock, active, T0, T0));
    }

    @Test
    void computes_aggregates_of_the_category() {
        save("10.00", 5, true);
        save("20.00", 7, true);
        save("30.05", 0, false);

        CategoryStatistics stats = adapter.statisticsFor(category);

        assertEquals(3, stats.productCount());
        assertEquals(2, stats.activeCount());
        assertEquals(new BigDecimal("20.02"), stats.averagePrice());
        assertEquals(new BigDecimal("10.00"), stats.minPrice());
        assertEquals(new BigDecimal("30.05"), stats.maxPrice());
        assertEquals(12, stats.totalStock());
    }

    @Test
    void category_match_is_case_insensitive() {
        save("10.00", 1, true);

        assertEquals(1, adapter.statisticsFor(category.toUpperCase(Locale.ROOT)).productCount());
    }

    @Test
    void empty_category_returns_empty_statistics() {
        assertEquals(CategoryStatistics.empty(), adapter.statisticsFor(category));
    }
}
