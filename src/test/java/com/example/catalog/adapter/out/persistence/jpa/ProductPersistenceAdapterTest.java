package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test del driven adapter di persistenza contro un PostgreSQL reale avviato da
 * Quarkus Dev Services (Testcontainers; serve Docker o Podman). Lo schema e' quello
 * delle migrazioni Flyway, quindi si verificano anche query, vincoli e tipi SQL.
 * <p>
 * Isolamento: ogni test gira in una transazione annullata a fine test
 * ({@link TestTransaction}) e usa SKU e categoria univoci, cosi' non interferisce
 * con i dati scritti dagli altri test che condividono lo stesso container.
 * <p>
 * Niente classi {@code @Nested}: ArC non ammette interceptor binding (come
 * {@code @TestTransaction}) su classi interne.
 * <p>
 * Escluso da {@code mvn test -Punit} tramite il tag {@code database}.
 */
@QuarkusTest
@TestTransaction
@Tag("database")
class ProductPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T10:00:00Z");

    @Inject
    ProductPersistenceAdapter adapter;

    @Inject
    EntityManager entityManager;

    private String category;

    @BeforeEach
    void setUp() {
        category = unique("cat");
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Product newProduct(String sku, String name, String price, boolean active) {
        return new Product(null, sku, name, "desc " + name, category,
                new BigDecimal(price), 10, active, T0, T0);
    }

    private Product saveNew(String name, String price, boolean active) {
        return adapter.save(newProduct(unique("SKU"), name, price, active));
    }

    /** Svuota il persistence context: la lettura successiva va davvero sul database. */
    private void detachAll() {
        entityManager.flush();
        entityManager.clear();
    }

    private PageResult<Product> searchInCategory(String name, String minPrice, String maxPrice, Boolean active,
                                                 int page, int size, String sortBy, SortDirection direction) {
        var criteria = new ProductSearchCriteria(
                name,
                category,
                minPrice == null ? null : new BigDecimal(minPrice),
                maxPrice == null ? null : new BigDecimal(maxPrice),
                active);
        return adapter.search(criteria, new PageRequest(page, size, sortBy, direction));
    }

    private static List<String> names(PageResult<Product> page) {
        return page.content().stream().map(Product::getName).toList();
    }

    // ------------------------------------------------------------ save

    @Test
    void save_insert_assigns_id_and_persists_all_fields() {
        String sku = unique("SKU");
        Product saved = adapter.save(newProduct(sku, "Mouse", "19.90", true));
        assertNotNull(saved.getId());

        detachAll();
        Product loaded = adapter.findById(saved.getId()).orElseThrow();

        assertEquals(sku, loaded.getSku());
        assertEquals("Mouse", loaded.getName());
        assertEquals("desc Mouse", loaded.getDescription());
        assertEquals(category, loaded.getCategory());
        assertEquals(0, new BigDecimal("19.90").compareTo(loaded.getPrice()));
        assertEquals(10, loaded.getStock());
        assertTrue(loaded.isActive());
        assertEquals(T0, loaded.getCreatedAt());
        assertEquals(T0, loaded.getUpdatedAt());
    }

    @Test
    void save_update_overwrites_fields_and_keeps_created_at() {
        Product saved = saveNew("Mouse", "19.90", true);
        detachAll();

        saved.setName("Mouse Pro");
        saved.setDescription(null);
        saved.setPrice(new BigDecimal("39.90"));
        saved.setActive(false);
        saved.setCreatedAt(T1); // ignorato: created_at non si modifica dopo l'insert
        saved.setUpdatedAt(T1);
        adapter.save(saved);

        detachAll();
        Product loaded = adapter.findById(saved.getId()).orElseThrow();

        assertEquals("Mouse Pro", loaded.getName());
        assertNull(loaded.getDescription());
        assertEquals(0, new BigDecimal("39.90").compareTo(loaded.getPrice()));
        assertFalse(loaded.isActive());
        assertEquals(T0, loaded.getCreatedAt());
        assertEquals(T1, loaded.getUpdatedAt());
    }

    @Test
    void save_update_of_missing_product_throws() {
        Product ghost = newProduct(unique("SKU"), "Fantasma", "1.00", true);
        ghost.setId(Long.MAX_VALUE);

        var ex = assertThrows(ProductNotFoundException.class, () -> adapter.save(ghost));
        assertEquals(Long.MAX_VALUE, ex.getProductId());
    }

    @Test
    void save_duplicate_sku_violates_unique_constraint() {
        String sku = unique("SKU");
        adapter.save(newProduct(sku, "Mouse", "19.90", true));

        assertThrows(PersistenceException.class,
                () -> adapter.save(newProduct(sku, "Altro", "5.00", true)));
    }

    // ------------------------------------------------------------ lookup

    @Test
    void find_missing_returns_empty() {
        assertTrue(adapter.findById(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void exists_by_sku() {
        Product saved = saveNew("Mouse", "19.90", true);

        assertTrue(adapter.existsBySku(saved.getSku()));
        assertFalse(adapter.existsBySku(unique("NOPE")));
    }

    @Test
    void delete_existing_and_missing() {
        Product saved = saveNew("Mouse", "19.90", true);

        assertTrue(adapter.deleteById(saved.getId()));
        detachAll();
        assertTrue(adapter.findById(saved.getId()).isEmpty());
        assertFalse(adapter.deleteById(saved.getId()));
    }

    // ------------------------------------------------------------ search

    private void seedSearchData() {
        saveNew("Mouse ottico", "15.00", true);
        saveNew("Mouse wireless", "35.00", true);
        saveNew("Monitor 27", "299.00", true);
        saveNew("Mouse vintage", "5.00", false);
        detachAll();
    }

    @Test
    void search_category_only_returns_all_products_of_category() {
        seedSearchData();

        var page = searchInCategory(null, null, null, null, 0, 20, "name", SortDirection.ASC);

        assertEquals(4, page.totalElements());
        assertEquals(List.of("Monitor 27", "Mouse ottico", "Mouse vintage", "Mouse wireless"), names(page));
    }

    @Test
    void search_category_match_is_case_insensitive() {
        seedSearchData();

        var criteria = new ProductSearchCriteria(null, category.toUpperCase(), null, null, null);

        var page = adapter.search(criteria, new PageRequest(0, 20, "name", SortDirection.ASC));

        assertEquals(4, page.totalElements());
    }

    @Test
    void search_name_filter_is_case_insensitive_contains() {
        seedSearchData();

        var page = searchInCategory("MOUSE", null, null, null, 0, 20, "name", SortDirection.ASC);

        assertEquals(List.of("Mouse ottico", "Mouse vintage", "Mouse wireless"), names(page));
    }

    @Test
    void search_price_range_is_inclusive() {
        seedSearchData();

        var page = searchInCategory(null, "15.00", "35.00", null, 0, 20, "price", SortDirection.ASC);

        assertEquals(List.of("Mouse ottico", "Mouse wireless"), names(page));
    }

    @Test
    void search_active_filter() {
        seedSearchData();

        var page = searchInCategory(null, null, null, false, 0, 20, "name", SortDirection.ASC);

        assertEquals(List.of("Mouse vintage"), names(page));
    }

    @Test
    void search_combined_filters_sorted_by_price_desc() {
        seedSearchData();

        var page = searchInCategory("mouse", "10", "40", true, 0, 20, "price", SortDirection.DESC);

        assertEquals(2, page.totalElements());
        assertEquals(List.of("Mouse wireless", "Mouse ottico"), names(page));
    }

    @Test
    void search_paginates_with_total_count() {
        seedSearchData();

        var first = searchInCategory(null, null, null, null, 0, 3, "price", SortDirection.ASC);
        var second = searchInCategory(null, null, null, null, 1, 3, "price", SortDirection.ASC);

        assertEquals(4, first.totalElements());
        assertEquals(2, first.totalPages());
        assertEquals(List.of("Mouse vintage", "Mouse ottico", "Mouse wireless"), names(first));
        assertEquals(List.of("Monitor 27"), names(second));
    }

    @Test
    void search_unknown_sort_field_falls_back_to_id() {
        seedSearchData();

        var page = searchInCategory(null, null, null, null, 0, 20, "description; drop table product", SortDirection.ASC);

        assertEquals(List.of("Mouse ottico", "Mouse wireless", "Monitor 27", "Mouse vintage"), names(page));
    }

    @Test
    void search_no_match_returns_empty_page() {
        seedSearchData();

        var page = searchInCategory("inesistente", null, null, null, 0, 20, "name", SortDirection.ASC);

        assertTrue(page.content().isEmpty());
        assertEquals(0, page.totalElements());
    }
}
