package com.example.catalog.adapter.out.persistence.jpa.reactive;

import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.domain.model.Product;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.vertx.RunOnVertxContext;
import io.quarkus.test.hibernate.reactive.panache.TransactionalUniAsserter;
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
 * Stessi casi di {@code CategoryStatisticsPersistenceAdapterTest}, sulla sessione reattiva.
 * Ogni passo del {@link TransactionalUniAsserter} e' una transazione confermata: isolamento con categoria univoca.
 */
@QuarkusTest
@Tag("database")
@RunOnVertxContext
class ReactiveCategoryStatisticsPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    @Inject
    ReactiveCategoryStatisticsPersistenceAdapter adapter;

    @Inject
    ReactiveProductPersistenceAdapter productAdapter;

    private String category;

    @BeforeEach
    void setUp() {
        category = "RCat-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private void save(TransactionalUniAsserter asserter, String price, int stock, boolean active) {
        asserter.execute(() -> productAdapter.save(new Product(null, "SKU-" + UUID.randomUUID().toString().substring(0, 8),
                "p", null, category, new BigDecimal(price), stock, active, T0, T0)));
    }

    @Test
    void computes_aggregates_of_the_category(TransactionalUniAsserter asserter) {
        save(asserter, "10.00", 5, true);
        save(asserter, "20.00", 7, true);
        save(asserter, "30.05", 0, false);

        asserter.assertThat(() -> adapter.statisticsFor(category), stats -> {
            assertEquals(3, stats.productCount());
            assertEquals(2, stats.activeCount());
            assertEquals(new BigDecimal("20.02"), stats.averagePrice());
            assertEquals(new BigDecimal("10.00"), stats.minPrice());
            assertEquals(new BigDecimal("30.05"), stats.maxPrice());
            assertEquals(12, stats.totalStock());
        });
    }

    @Test
    void category_match_is_case_insensitive(TransactionalUniAsserter asserter) {
        save(asserter, "10.00", 1, true);

        asserter.assertThat(() -> adapter.statisticsFor(category.toUpperCase(Locale.ROOT)),
                stats -> assertEquals(1, stats.productCount()));
    }

    @Test
    void empty_category_returns_empty_statistics(TransactionalUniAsserter asserter) {
        asserter.assertEquals(() -> adapter.statisticsFor(category), CategoryStatistics.empty());
    }
}
