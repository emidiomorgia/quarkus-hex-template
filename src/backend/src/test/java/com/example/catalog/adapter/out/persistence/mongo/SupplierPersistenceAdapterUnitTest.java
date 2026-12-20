package com.example.catalog.adapter.out.persistence.mongo;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import com.example.catalog.adapter.out.persistence.mongo.mapper.SupplierDocumentMapper;
import com.example.catalog.adapter.out.persistence.mongo.repository.SupplierPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.model.Supplier;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoWriteException;
import com.mongodb.ServerAddress;
import com.mongodb.WriteError;
import io.quarkus.mongodb.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import org.bson.BsonDocument;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit test del driven adapter MongoDB: nessun Quarkus, nessun MongoDB.
 * <p>
 * Repository Panache e query sono mock, il mapper MapStruct e' reale. Si verifica
 * la logica propria dell'adapter: filtro e ordinamento BSON, paginazione,
 * conversione String &lt;-&gt; ObjectId, insert vs update, traduzione dell'errore
 * di chiave duplicata. La correttezza delle query su MongoDB e' verificata da
 * {@link SupplierPersistenceAdapterTest}.
 */
@ExtendWith(MockitoExtension.class)
class SupplierPersistenceAdapterUnitTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T10:00:00Z");

    @Mock
    SupplierPanacheRepository panacheRepository;

    @Mock
    PanacheQuery<SupplierDocument> query;

    @Captor
    ArgumentCaptor<Bson> filterCaptor;

    @Captor
    ArgumentCaptor<Bson> sortCaptor;

    @Captor
    ArgumentCaptor<Page> pageCaptor;

    @Captor
    ArgumentCaptor<SupplierDocument> documentCaptor;

    private SupplierPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new SupplierPersistenceAdapter(panacheRepository, Mappers.getMapper(SupplierDocumentMapper.class));
    }

    private static BsonDocument bson(Bson value) {
        return value.toBsonDocument(BsonDocument.class, MongoClientSettings.getDefaultCodecRegistry());
    }

    private static SupplierDocument document(ObjectId id, String code, String name) {
        var d = new SupplierDocument();
        d.setId(id);
        d.setCode(code);
        d.setName(name);
        d.setEmail(code.toLowerCase() + "@example.com");
        d.setCountry("IT");
        d.setCategories(new ArrayList<>(List.of("audio")));
        d.setActive(true);
        d.setCreatedAt(T0);
        d.setUpdatedAt(T0);
        return d;
    }

    private static Supplier supplier(String id, Instant createdAt, Instant updatedAt) {
        return new Supplier(id, "SUP-1", "Periferiche Srl", "a@b.it", "FR",
                new ArrayList<>(List.of("video")), false, createdAt, updatedAt);
    }

    @Nested
    @DisplayName("search")
    class Search {

        private final PageRequest firstPage = new PageRequest(0, 20, "name", SortDirection.ASC);

        private void stubQueryResult(List<SupplierDocument> rows, long total) {
            when(panacheRepository.find(any(Bson.class), any(Bson.class))).thenReturn(query);
            when(query.page(any(Page.class))).thenReturn(query);
            when(query.list()).thenReturn(rows);
            when(query.count()).thenReturn(total);
        }

        @Test
        void without_criteria_uses_empty_filter() {
            stubQueryResult(List.of(), 0);

            adapter.search(new SupplierSearchCriteria(null, null, null, null), firstPage);

            verify(panacheRepository).find(filterCaptor.capture(), sortCaptor.capture());
            assertEquals(new BsonDocument(), bson(filterCaptor.getValue()));
            assertEquals(BsonDocument.parse("{name: 1, _id: 1}"), bson(sortCaptor.getValue()));
        }

        @Test
        void all_criteria_build_bson_filter_with_quoted_regex() {
            stubQueryResult(List.of(), 0);

            adapter.search(new SupplierSearchCriteria("peri.*", "IT", "audio", true), firstPage);

            verify(panacheRepository).find(filterCaptor.capture(), any(Bson.class));
            assertEquals(BsonDocument.parse("""
                    {$and: [
                      {name: {$regex: "\\\\Qperi.*\\\\E", $options: "i"}},
                      {country: "IT"},
                      {categories: "audio"},
                      {active: true}
                    ]}"""), bson(filterCaptor.getValue()));
        }

        @Test
        void desc_direction_on_whitelisted_field() {
            stubQueryResult(List.of(), 0);

            adapter.search(new SupplierSearchCriteria(null, null, null, null),
                    new PageRequest(0, 20, "code", SortDirection.DESC));

            verify(panacheRepository).find(any(Bson.class), sortCaptor.capture());
            assertEquals(BsonDocument.parse("{code: -1, _id: 1}"), bson(sortCaptor.getValue()));
        }

        @Test
        void unknown_sort_field_falls_back_to_id() {
            stubQueryResult(List.of(), 0);

            adapter.search(new SupplierSearchCriteria(null, null, null, null),
                    new PageRequest(0, 20, "$where", SortDirection.ASC));

            verify(panacheRepository).find(any(Bson.class), sortCaptor.capture());
            assertEquals(BsonDocument.parse("{_id: 1}"), bson(sortCaptor.getValue()));
        }

        @Test
        void applies_page_and_maps_documents_with_total() {
            ObjectId id1 = new ObjectId();
            stubQueryResult(List.of(document(id1, "A-1", "Primo"), document(new ObjectId(), "A-2", "Secondo")), 42);

            PageResult<Supplier> page = adapter.search(new SupplierSearchCriteria(null, null, null, null),
                    new PageRequest(2, 10, "name", SortDirection.ASC));

            verify(query).page(pageCaptor.capture());
            assertEquals(2, pageCaptor.getValue().index);
            assertEquals(10, pageCaptor.getValue().size);

            assertEquals(42, page.totalElements());
            assertEquals(5, page.totalPages());
            assertEquals(List.of("A-1", "A-2"), page.content().stream().map(Supplier::getCode).toList());
            assertEquals(id1.toHexString(), page.content().get(0).getId());
        }
    }

    @Nested
    @DisplayName("save")
    class Save {

        @Test
        void insert_persists_new_document_and_returns_generated_id() {
            ObjectId generated = new ObjectId();
            doAnswer(inv -> {
                inv.getArgument(0, SupplierDocument.class).setId(generated); // simula MongoDB
                return null;
            }).when(panacheRepository).persist(any(SupplierDocument.class));

            Supplier saved = adapter.save(supplier(null, T0, T0));

            verify(panacheRepository).persist(documentCaptor.capture());
            verify(panacheRepository, never()).update(any(SupplierDocument.class));
            assertEquals("SUP-1", documentCaptor.getValue().getCode());
            assertEquals(List.of("video"), documentCaptor.getValue().getCategories());
            assertEquals(T0, documentCaptor.getValue().getCreatedAt());
            assertEquals(generated.toHexString(), saved.getId());
        }

        @Test
        void update_rewrites_existing_document_and_keeps_created_at() {
            ObjectId id = new ObjectId();
            SupplierDocument stored = document(id, "OLD", "Vecchio");
            when(panacheRepository.findByIdOptional(id)).thenReturn(Optional.of(stored));

            Supplier saved = adapter.save(supplier(id.toHexString(), T1, T1));

            verify(panacheRepository).update(documentCaptor.capture());
            verify(panacheRepository, never()).persist(any(SupplierDocument.class));
            SupplierDocument written = documentCaptor.getValue();
            assertEquals(id, written.getId());
            assertEquals("SUP-1", written.getCode());
            assertEquals("FR", written.getCountry());
            assertEquals(List.of("video"), written.getCategories());
            assertEquals(T0, written.getCreatedAt());
            assertEquals(T1, written.getUpdatedAt());
            assertEquals(T0, saved.getCreatedAt());
        }

        @Test
        void update_of_missing_document_throws() {
            ObjectId id = new ObjectId();
            when(panacheRepository.findByIdOptional(id)).thenReturn(Optional.empty());

            var ex = assertThrows(SupplierNotFoundException.class,
                    () -> adapter.save(supplier(id.toHexString(), T0, T0)));

            assertEquals(id.toHexString(), ex.getSupplierId());
            verify(panacheRepository, never()).update(any(SupplierDocument.class));
        }

        @Test
        void update_with_malformed_id_throws_not_found_without_querying() {
            assertThrows(SupplierNotFoundException.class, () -> adapter.save(supplier("not-an-object-id", T0, T0)));
            verifyNoInteractions(panacheRepository);
        }

        @Test
        void duplicate_key_error_is_translated() {
            doThrow(new MongoWriteException(new WriteError(11000, "E11000 duplicate key", new BsonDocument()),
                    new ServerAddress())).when(panacheRepository).persist(any(SupplierDocument.class));

            var ex = assertThrows(DuplicateSupplierCodeException.class, () -> adapter.save(supplier(null, T0, T0)));
            assertEquals("SUP-1", ex.getCode());
        }

        @Test
        void other_write_errors_are_propagated() {
            doThrow(new MongoWriteException(new WriteError(121, "validation failed", new BsonDocument()),
                    new ServerAddress())).when(panacheRepository).persist(any(SupplierDocument.class));

            assertThrows(MongoWriteException.class, () -> adapter.save(supplier(null, T0, T0)));
        }
    }

    @Nested
    @DisplayName("findById / existsByCode / deleteById")
    class Lookup {

        @Test
        void find_by_id_converts_string_to_object_id() {
            ObjectId id = new ObjectId();
            when(panacheRepository.findByIdOptional(id)).thenReturn(Optional.of(document(id, "A-1", "Primo")));

            Supplier supplier = adapter.findById(id.toHexString()).orElseThrow();

            assertEquals(id.toHexString(), supplier.getId());
            assertEquals("A-1", supplier.getCode());
        }

        @Test
        void find_by_malformed_id_returns_empty_without_querying() {
            assertTrue(adapter.findById("42").isEmpty());
            assertTrue(adapter.findById(null).isEmpty());
            verifyNoInteractions(panacheRepository);
        }

        @Test
        void exists_by_code_counts_with_equality_filter() {
            when(panacheRepository.count(any(Bson.class))).thenReturn(1L);

            assertTrue(adapter.existsByCode("A-1"));

            verify(panacheRepository).count(filterCaptor.capture());
            assertEquals(BsonDocument.parse("{code: \"A-1\"}"), bson(filterCaptor.getValue()));
        }

        @Test
        void delete_by_id_delegates_and_tolerates_malformed_id() {
            ObjectId id = new ObjectId();
            when(panacheRepository.deleteById(id)).thenReturn(true);

            assertTrue(adapter.deleteById(id.toHexString()));
            assertFalse(adapter.deleteById("malformed"));
        }
    }
}
