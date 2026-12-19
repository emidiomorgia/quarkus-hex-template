package com.example.catalog.adapter.out.persistence.jpa.reactive;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.exception.ProductNotFoundException;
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
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test dell'adapter Hibernate Reactive contro PostgreSQL reale (Dev Services), stessa tabella dello stack bloccante.
 * <p>
 * {@code @RunOnVertxContext}: Hibernate Reactive deve girare su un contesto Vert.x, non sul thread di JUnit.
 * {@link TransactionalUniAsserter} concatena i passi asincroni (il test termina quando l'intera catena si completa)
 * ed esegue ogni passo in una propria transazione reattiva, confermata. Niente rollback finale: l'isolamento viene
 * da categoria e SKU univoci per test, come per MongoDB.
 */
@QuarkusTest
@Tag("database")
@RunOnVertxContext
class ReactiveProductPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T10:00:00Z");

    @Inject
    ReactiveProductPersistenceAdapter adapter;

    private String category;

    @BeforeEach
    void setUp() {
        category = "rcat-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Product newProduct(String name, String price, boolean active) {
        return new Product(null, "SKU-" + UUID.randomUUID().toString().substring(0, 8), name, "desc", category,
                new BigDecimal(price), 10, active, T0, T0);
    }

    @Test
    void save_insert_assigns_id_and_find_reads_it_back(TransactionalUniAsserter asserter) {
        asserter.assertThat(
                () -> adapter.save(newProduct("Mouse", "19.90", true))
                        .chain(saved -> adapter.findById(saved.getId())),
                found -> {
                    Product product = found.orElseThrow();
                    assertNotNull(product.getId());
                    assertEquals("Mouse", product.getName());
                    assertEquals(0, new BigDecimal("19.90").compareTo(product.getPrice()));
                    assertEquals(T0, product.getCreatedAt());
                });
    }

    @Test
    void save_update_changes_fields_and_keeps_created_at(TransactionalUniAsserter asserter) {
        asserter.assertThat(
                () -> adapter.save(newProduct("Mouse", "19.90", true))
                        .chain(saved -> {
                            saved.setName("Mouse Pro");
                            saved.setCreatedAt(T1);
                            saved.setUpdatedAt(T1);
                            return adapter.save(saved);
                        }),
                updated -> {
                    assertEquals("Mouse Pro", updated.getName());
                    assertEquals(T0, updated.getCreatedAt());
                    assertEquals(T1, updated.getUpdatedAt());
                });
    }

    @Test
    void save_of_missing_id_fails(TransactionalUniAsserter asserter) {
        Product ghost = newProduct("Ghost", "1.00", true);
        ghost.setId(Long.MAX_VALUE);
        asserter.assertFailedWith(() -> adapter.save(ghost), ProductNotFoundException.class);
    }

    @Test
    void exists_by_sku_and_delete(TransactionalUniAsserter asserter) {
        Product product = newProduct("Mouse", "19.90", true);
        asserter.execute(() -> adapter.save(product).invoke(saved -> product.setId(saved.getId())));
        asserter.assertEquals(() -> adapter.existsBySku(product.getSku()), true);
        asserter.assertEquals(() -> adapter.deleteById(product.getId()), true);
        asserter.assertEquals(() -> adapter.existsBySku(product.getSku()), false);
        asserter.assertEquals(() -> adapter.deleteById(product.getId()), false);
    }

    @Test
    void search_filters_sorts_and_paginates(TransactionalUniAsserter asserter) {
        asserter.execute(() -> adapter.save(newProduct("Mouse ottico", "15.00", true)));
        asserter.execute(() -> adapter.save(newProduct("Mouse wireless", "35.00", true)));
        asserter.execute(() -> adapter.save(newProduct("Mouse vintage", "5.00", false)));

        asserter.assertThat(
                () -> adapter.search(new ProductSearchCriteria("MOUSE", category.toUpperCase(), null, null, true),
                        new PageRequest(0, 1, "price", SortDirection.DESC)),
                page -> {
                    assertEquals(2, page.totalElements());
                    assertEquals(1, page.content().size());
                    assertEquals("Mouse wireless", page.content().getFirst().getName());
                });
    }

    @Test
    void stream_emits_all_matching_products_in_order(TransactionalUniAsserter asserter) {
        asserter.execute(() -> adapter.save(newProduct("B", "20.00", true)));
        asserter.execute(() -> adapter.save(newProduct("A", "10.00", true)));
        asserter.execute(() -> adapter.save(newProduct("C", "30.00", true)));

        asserter.assertThat(
                () -> adapter.stream(new ProductSearchCriteria(null, category, null, null, null), "name", SortDirection.ASC)
                        .collect().asList(),
                products -> assertEquals(List.of("A", "B", "C"), products.stream().map(Product::getName).toList()));
    }

    @Test
    void search_on_empty_category_returns_nothing(TransactionalUniAsserter asserter) {
        asserter.assertThat(
                () -> adapter.search(new ProductSearchCriteria(null, category, null, null, null),
                        new PageRequest(0, 20, "name", SortDirection.ASC)),
                page -> assertTrue(page.content().isEmpty()));
    }
}
