package com.example.catalog.adapter.out.persistence.mongo.reactive;

import com.example.catalog.adapter.out.persistence.mongo.repository.SupplierPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.model.Supplier;
import com.mongodb.client.model.Filters;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test dell'adapter MongoDB reattivo contro MongoDB reale (Dev Services), stessa collection dello stack bloccante.
 * <p>
 * Il client MongoDB reattivo non richiede un contesto Vert.x: basta attendere i Uni con {@code await()}.
 * Isolamento come in {@code SupplierPersistenceAdapterTest}: categoria univoca e pulizia in {@code @AfterEach}
 * (fatta con il repository bloccante, che punta alla stessa collection).
 */
@QuarkusTest
@Tag("database")
class ReactiveSupplierPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    @Inject
    ReactiveSupplierPersistenceAdapter adapter;

    @Inject
    SupplierPanacheRepository blockingRepository;

    private String tag;

    @BeforeEach
    void setUp() {
        tag = "rtag-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @AfterEach
    void cleanUp() {
        blockingRepository.mongoCollection().deleteMany(Filters.eq("categories", tag));
    }

    private static <T> T await(Uni<T> uni) {
        return uni.await().atMost(Duration.ofSeconds(10));
    }

    private Supplier newSupplier(String code, String name, boolean active) {
        return new Supplier(null, code, name, code.toLowerCase() + "@example.com", "IT",
                new ArrayList<>(List.of(tag)), active, T0, T0);
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void save_insert_and_find_by_id() {
        Supplier saved = await(adapter.save(newSupplier(unique("SUP"), "Periferiche Srl", true)));

        assertTrue(ObjectId.isValid(saved.getId()));
        assertEquals("Periferiche Srl", await(adapter.findById(saved.getId())).orElseThrow().getName());
    }

    @Test
    void save_update_rewrites_document() {
        Supplier saved = await(adapter.save(newSupplier(unique("SUP"), "Vecchio", true)));
        saved.setName("Nuovo");

        await(adapter.save(saved));

        assertEquals("Nuovo", await(adapter.findById(saved.getId())).orElseThrow().getName());
    }

    @Test
    void duplicate_code_is_translated_by_the_unique_index() {
        String code = unique("SUP");
        await(adapter.save(newSupplier(code, "Primo", true)));

        assertThrows(DuplicateSupplierCodeException.class, () -> await(adapter.save(newSupplier(code, "Secondo", true))));
    }

    @Test
    void exists_and_delete() {
        String code = unique("SUP");
        Supplier saved = await(adapter.save(newSupplier(code, "Periferiche", true)));

        assertTrue(await(adapter.existsByCode(code)));
        assertTrue(await(adapter.deleteById(saved.getId())));
        assertFalse(await(adapter.existsByCode(code)));
        assertFalse(await(adapter.deleteById(saved.getId())));
    }

    @Test
    void search_and_stream_on_the_same_filters() {
        await(adapter.save(newSupplier(unique("B"), "Bravo", true)));
        await(adapter.save(newSupplier(unique("A"), "Alfa", true)));
        await(adapter.save(newSupplier(unique("C"), "Charlie", false)));
        var criteria = new SupplierSearchCriteria(null, "IT", tag, true);

        var page = await(adapter.search(criteria, new PageRequest(0, 1, "name", SortDirection.ASC)));
        assertEquals(2, page.totalElements());
        assertEquals("Alfa", page.content().getFirst().getName());

        List<Supplier> streamed = await(adapter.stream(criteria, "name", SortDirection.DESC).collect().asList());
        assertEquals(List.of("Bravo", "Alfa"), streamed.stream().map(Supplier::getName).toList());
    }

    @Test
    void invalid_id_is_not_found() {
        assertTrue(await(adapter.findById("nope")).isEmpty());
    }
}
