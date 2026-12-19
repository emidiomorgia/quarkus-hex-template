package com.example.catalog.adapter.out.persistence.mongo.reactive;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import com.example.catalog.adapter.out.persistence.mongo.mapper.SupplierDocumentMapper;
import com.example.catalog.adapter.out.persistence.mongo.reactive.repository.ReactiveSupplierPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.model.Supplier;
import com.mongodb.MongoWriteException;
import com.mongodb.ServerAddress;
import com.mongodb.WriteError;
import io.quarkus.mongodb.panache.reactive.ReactivePanacheQuery;
import io.quarkus.panache.common.Page;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import org.bson.BsonDocument;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Unit test dell'adapter MongoDB reattivo: repository Panache reattivo mock, mapper reale. */
@ExtendWith(MockitoExtension.class)
class ReactiveSupplierPersistenceAdapterUnitTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final ObjectId ID = new ObjectId("665f1c2e8a1b2c3d4e5f6789");

    @Mock
    ReactiveSupplierPanacheRepository panacheRepository;
    @Mock
    ReactivePanacheQuery<SupplierDocument> query;

    private ReactiveSupplierPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ReactiveSupplierPersistenceAdapter(panacheRepository, Mappers.getMapper(SupplierDocumentMapper.class));
    }

    private static <T> T await(Uni<T> uni) {
        return uni.await().atMost(Duration.ofSeconds(5));
    }

    private static SupplierDocument document(ObjectId id, String code) {
        var document = new SupplierDocument();
        document.setId(id);
        document.setCode(code);
        document.setName("Periferiche Srl");
        document.setCountry("IT");
        document.setCategories(new java.util.ArrayList<>(List.of("audio")));
        document.setActive(true);
        document.setCreatedAt(T0);
        document.setUpdatedAt(T0);
        return document;
    }

    private static Supplier supplier(String id) {
        return new Supplier(id, "SUP-1", "Nuovo nome", "a@example.com", "FR", List.of("video"), false, T0, T0);
    }

    private static MongoWriteException writeError(int code) {
        return new MongoWriteException(new WriteError(code, "write error", new BsonDocument()), new ServerAddress());
    }

    @Test
    void search_combines_list_and_count() {
        when(panacheRepository.find(any(Bson.class), any(Bson.class))).thenReturn(query);
        when(query.page(any(Page.class))).thenReturn(query);
        when(query.list()).thenReturn(Uni.createFrom().item(List.of(document(ID, "SUP-1"))));
        when(query.count()).thenReturn(Uni.createFrom().item(7L));

        var page = await(adapter.search(new SupplierSearchCriteria(null, null, null, null),
                new PageRequest(0, 5, "code", SortDirection.ASC)));

        assertEquals(7, page.totalElements());
        assertEquals(ID.toHexString(), page.content().getFirst().getId());
    }

    @Test
    void stream_maps_documents_from_the_cursor() {
        when(panacheRepository.find(any(Bson.class), any(Bson.class))).thenReturn(query);
        when(query.stream()).thenReturn(Multi.createFrom().items(document(ID, "SUP-1"), document(new ObjectId(), "SUP-2")));

        List<Supplier> items = adapter.stream(new SupplierSearchCriteria(null, null, null, null), "code", SortDirection.ASC)
                .collect().asList().await().atMost(Duration.ofSeconds(5));

        assertEquals(List.of("SUP-1", "SUP-2"), items.stream().map(Supplier::getCode).toList());
    }

    @Test
    void invalid_id_returns_empty_without_querying() {
        assertTrue(await(adapter.findById("nope")).isEmpty());
        assertFalse(await(adapter.deleteById("nope")));
        verifyNoInteractions(panacheRepository);
    }

    @Test
    void find_by_id_maps_document() {
        when(panacheRepository.findById(ID)).thenReturn(Uni.createFrom().item(document(ID, "SUP-1")));

        assertEquals("SUP-1", await(adapter.findById(ID.toHexString())).orElseThrow().getCode());
    }

    @Test
    void save_new_supplier_persists() {
        when(panacheRepository.persist(any(SupplierDocument.class))).thenAnswer(invocation -> {
            SupplierDocument persisted = invocation.getArgument(0);
            persisted.setId(ID);
            return Uni.createFrom().item(persisted);
        });

        assertEquals(ID.toHexString(), await(adapter.save(supplier(null))).getId());
    }

    @Test
    void save_existing_supplier_reads_copies_and_updates() {
        var stored = document(ID, "SUP-1");
        when(panacheRepository.findById(ID)).thenReturn(Uni.createFrom().item(stored));
        when(panacheRepository.update(stored)).thenReturn(Uni.createFrom().item(stored));

        Supplier saved = await(adapter.save(supplier(ID.toHexString())));

        assertEquals("Nuovo nome", saved.getName());
        assertEquals(List.of("video"), stored.getCategories());
    }

    @Test
    void save_missing_supplier_fails_with_not_found() {
        when(panacheRepository.findById(ID)).thenReturn(Uni.createFrom().nullItem());

        assertThrows(SupplierNotFoundException.class, () -> await(adapter.save(supplier(ID.toHexString()))));
    }

    @Test
    void duplicate_key_failure_is_translated() {
        when(panacheRepository.persist(any(SupplierDocument.class)))
                .thenReturn(Uni.createFrom().failure(writeError(11000)));

        var ex = assertThrows(DuplicateSupplierCodeException.class, () -> await(adapter.save(supplier(null))));
        assertEquals("SUP-1", ex.getCode());
    }

    @Test
    void other_write_failures_are_propagated() {
        when(panacheRepository.persist(any(SupplierDocument.class)))
                .thenReturn(Uni.createFrom().failure(writeError(121)));

        assertThrows(MongoWriteException.class, () -> await(adapter.save(supplier(null))));
    }
}
