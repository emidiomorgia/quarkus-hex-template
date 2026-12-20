package com.example.catalog.adapter.out.persistence.mongo;

import com.example.catalog.adapter.out.persistence.mongo.repository.SupplierPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.model.Supplier;
import com.mongodb.client.model.Filters;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test del driven adapter MongoDB contro un MongoDB reale avviato da Quarkus
 * Dev Services (Testcontainers; serve Docker o Podman). Gli indici, compreso
 * quello unique sul codice, sono creati all'avvio da {@link SupplierIndexInitializer}.
 * <p>
 * Isolamento: MongoDB non partecipa a {@code @TestTransaction}, quindi ogni test
 * marca i propri documenti con una categoria univoca e li cancella in {@code @AfterEach}.
 * <p>
 * Escluso da {@code mvn test -Punit} tramite il tag {@code database}.
 */
@QuarkusTest
@Tag("database")
class SupplierPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T10:00:00Z");

    @Inject
    SupplierPersistenceAdapter adapter;

    @Inject
    SupplierPanacheRepository panacheRepository;

    /** Categoria univoca del test: isola le ricerche e permette la pulizia. */
    private String tag;

    @BeforeEach
    void setUp() {
        tag = unique("tag").toLowerCase();
    }

    @AfterEach
    void cleanUp() {
        panacheRepository.mongoCollection().deleteMany(Filters.eq("categories", tag));
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Supplier newSupplier(String code, String name, String country, boolean active, String... categories) {
        List<String> all = new ArrayList<>(List.of(categories));
        all.add(tag);
        return new Supplier(null, code, name, code.toLowerCase() + "@example.com", country,
                all, active, T0, T0);
    }

    private Supplier saveNew(String name, String country, boolean active, String... categories) {
        return adapter.save(newSupplier(unique("SUP"), name, country, active, categories));
    }

    private PageResult<Supplier> searchTagged(String name, String country, Boolean active,
                                              int page, int size, String sortBy, SortDirection direction) {
        return adapter.search(new SupplierSearchCriteria(name, country, tag, active),
                new PageRequest(page, size, sortBy, direction));
    }

    private static List<String> names(PageResult<Supplier> page) {
        return page.content().stream().map(Supplier::getName).toList();
    }

    // ------------------------------------------------------------ save

    @Test
    void save_insert_assigns_object_id_and_persists_all_fields() {
        String code = unique("SUP");
        Supplier saved = adapter.save(newSupplier(code, "Periferiche Srl", "IT", true, "audio"));
        assertNotNull(saved.getId());
        assertTrue(ObjectId.isValid(saved.getId()));

        Supplier loaded = adapter.findById(saved.getId()).orElseThrow();

        assertEquals(code, loaded.getCode());
        assertEquals("Periferiche Srl", loaded.getName());
        assertEquals(code.toLowerCase() + "@example.com", loaded.getEmail());
        assertEquals("IT", loaded.getCountry());
        assertEquals(List.of("audio", tag), loaded.getCategories());
        assertTrue(loaded.isActive());
        assertEquals(T0, loaded.getCreatedAt());
        assertEquals(T0, loaded.getUpdatedAt());
    }

    @Test
    void save_update_overwrites_fields_and_keeps_created_at() {
        Supplier saved = saveNew("Periferiche Srl", "IT", true, "audio");

        saved.setName("Periferiche Spa");
        saved.setCountry("FR");
        saved.setCategories(new ArrayList<>(List.of("video", tag)));
        saved.setActive(false);
        saved.setCreatedAt(T1); // ignorato: createdAt non si modifica dopo l'insert
        saved.setUpdatedAt(T1);
        adapter.save(saved);

        Supplier loaded = adapter.findById(saved.getId()).orElseThrow();

        assertEquals("Periferiche Spa", loaded.getName());
        assertEquals("FR", loaded.getCountry());
        assertEquals(List.of("video", tag), loaded.getCategories());
        assertFalse(loaded.isActive());
        assertEquals(T0, loaded.getCreatedAt());
        assertEquals(T1, loaded.getUpdatedAt());
    }

    @Test
    void save_update_of_missing_supplier_throws() {
        Supplier ghost = newSupplier(unique("SUP"), "Fantasma", "IT", true);
        ghost.setId(new ObjectId().toHexString());

        assertThrows(SupplierNotFoundException.class, () -> adapter.save(ghost));
    }

    @Test
    void save_duplicate_code_violates_unique_index() {
        String code = unique("SUP");
        adapter.save(newSupplier(code, "Primo", "IT", true));

        var ex = assertThrows(DuplicateSupplierCodeException.class,
                () -> adapter.save(newSupplier(code, "Secondo", "IT", true)));
        assertEquals(code, ex.getCode());
    }

    // ------------------------------------------------------------ lookup

    @Test
    void find_missing_or_malformed_id_returns_empty() {
        assertTrue(adapter.findById(new ObjectId().toHexString()).isEmpty());
        assertTrue(adapter.findById("non-un-object-id").isEmpty());
    }

    @Test
    void exists_by_code() {
        Supplier saved = saveNew("Periferiche Srl", "IT", true);

        assertTrue(adapter.existsByCode(saved.getCode()));
        assertFalse(adapter.existsByCode(unique("NOPE")));
    }

    @Test
    void delete_existing_and_missing() {
        Supplier saved = saveNew("Periferiche Srl", "IT", true);

        assertTrue(adapter.deleteById(saved.getId()));
        assertTrue(adapter.findById(saved.getId()).isEmpty());
        assertFalse(adapter.deleteById(saved.getId()));
    }

    // ------------------------------------------------------------ search

    private void seedSearchData() {
        saveNew("Periferiche Nord", "IT", true, "peripherals", "audio");
        saveNew("Periferiche Sud", "IT", true, "peripherals");
        saveNew("Audio France", "FR", true, "audio");
        saveNew("Periferiche Vecchie", "IT", false, "peripherals");
    }

    @Test
    void search_category_only_returns_all_tagged_suppliers() {
        seedSearchData();

        var page = searchTagged(null, null, null, 0, 20, "name", SortDirection.ASC);

        assertEquals(4, page.totalElements());
        assertEquals(List.of("Audio France", "Periferiche Nord", "Periferiche Sud", "Periferiche Vecchie"),
                names(page));
    }

    @Test
    void search_name_filter_is_case_insensitive_contains() {
        seedSearchData();

        var page = searchTagged("CHE S", null, null, 0, 20, "name", SortDirection.ASC);

        assertEquals(List.of("Periferiche Sud"), names(page));
    }

    @Test
    void search_name_filter_is_not_interpreted_as_regex() {
        seedSearchData();

        var page = searchTagged(".*", null, null, 0, 20, "name", SortDirection.ASC);

        assertEquals(0, page.totalElements());
    }

    @Test
    void search_category_matches_element_of_array() {
        seedSearchData();

        var criteria = new SupplierSearchCriteria(null, null, "audio", null);
        var page = adapter.search(criteria, new PageRequest(0, 100, "name", SortDirection.ASC));

        assertTrue(names(page).containsAll(List.of("Audio France", "Periferiche Nord")));
        assertFalse(names(page).contains("Periferiche Sud"));
    }

    @Test
    void search_combined_filters_sorted_desc() {
        seedSearchData();

        var page = searchTagged("periferiche", "IT", true, 0, 20, "name", SortDirection.DESC);

        assertEquals(List.of("Periferiche Sud", "Periferiche Nord"), names(page));
    }

    @Test
    void search_paginates_with_total_count() {
        seedSearchData();

        var first = searchTagged(null, null, null, 0, 3, "name", SortDirection.ASC);
        var second = searchTagged(null, null, null, 1, 3, "name", SortDirection.ASC);

        assertEquals(4, first.totalElements());
        assertEquals(2, first.totalPages());
        assertEquals(3, first.content().size());
        assertEquals(List.of("Periferiche Vecchie"), names(second));
    }

    @Test
    void search_unknown_sort_field_falls_back_to_insertion_order() {
        seedSearchData();

        var page = searchTagged(null, null, null, 0, 20, "$where", SortDirection.ASC);

        assertEquals(List.of("Periferiche Nord", "Periferiche Sud", "Audio France", "Periferiche Vecchie"),
                names(page));
    }
}
