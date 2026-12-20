package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.adapter.out.persistence.jpa.mapper.ProductEntityMapper;
import com.example.catalog.adapter.out.persistence.jpa.repository.ProductPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test del driven adapter di persistenza: nessun Quarkus, nessun database.
 * <p>
 * Il repository Panache e la query sono mock Mockito; il mapper e' quello reale
 * generato da MapStruct. Si verifica la logica propria dell'adapter: costruzione
 * della query HQL e dei parametri, whitelist e direzione dell'ordinamento,
 * paginazione, scelta insert/update, mappatura entity &lt;-&gt; modello.
 * <p>
 * Complementare a {@link ProductPersistenceAdapterTest}, che esegue le stesse
 * operazioni contro PostgreSQL reale: qui non si verifica che l'HQL sia corretto
 * per il database, solo che l'adapter lo componga come previsto.
 */
@ExtendWith(MockitoExtension.class)
class ProductPersistenceAdapterUnitTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T10:00:00Z");

    @Mock
    ProductPanacheRepository panacheRepository;

    @Mock
    PanacheQuery<ProductEntity> query;

    @Captor
    ArgumentCaptor<Sort> sortCaptor;

    @Captor
    ArgumentCaptor<Map<String, Object>> paramsCaptor;

    @Captor
    ArgumentCaptor<Page> pageCaptor;

    @Captor
    ArgumentCaptor<ProductEntity> entityCaptor;

    private ProductPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ProductPersistenceAdapter(panacheRepository, Mappers.getMapper(ProductEntityMapper.class));
    }

    private static ProductEntity entity(Long id, String sku, String name) {
        var e = new ProductEntity();
        e.setId(id);
        e.setSku(sku);
        e.setName(name);
        e.setDescription("desc " + name);
        e.setCategory("peripherals");
        e.setPrice(new BigDecimal("19.90"));
        e.setStock(7);
        e.setActive(true);
        e.setCreatedAt(T0);
        e.setUpdatedAt(T0);
        return e;
    }

    private static Product product(Long id, Instant createdAt, Instant updatedAt) {
        return new Product(id, "SKU-1", "Mouse", "d", "peripherals",
                new BigDecimal("29.90"), 3, false, createdAt, updatedAt);
    }

    private static List<String> columns(Sort sort) {
        return sort.getColumns().stream().map(c -> c.getName() + " " + c.getDirection()).toList();
    }

    @Nested
    @DisplayName("search")
    class Search {

        private final PageRequest firstPage = new PageRequest(0, 20, "name", SortDirection.ASC);

        /** Stub comune della catena query.page(...).list() / count(). */
        private void stubQueryResult(List<ProductEntity> rows, long total) {
            when(query.page(any(Page.class))).thenReturn(query);
            when(query.list()).thenReturn(rows);
            when(query.count()).thenReturn(total);
        }

        @Test
        void without_criteria_uses_find_all() {
            when(panacheRepository.findAll(any(Sort.class))).thenReturn(query);
            stubQueryResult(List.of(), 0);

            adapter.search(new ProductSearchCriteria(null, null, null, null, null), firstPage);

            verify(panacheRepository).findAll(sortCaptor.capture());
            verify(panacheRepository, never()).find(anyString(), any(Sort.class), anyMap());
            assertEquals(List.of("name Ascending", "id Ascending"), columns(sortCaptor.getValue()));
        }

        @Test
        void all_criteria_build_hql_conditions_and_parameters() {
            when(panacheRepository.find(anyString(), any(Sort.class), anyMap())).thenReturn(query);
            stubQueryResult(List.of(), 0);

            var criteria = new ProductSearchCriteria(
                    "MoUsE", "PERIPHERALS", new BigDecimal("10"), new BigDecimal("40"), true);
            adapter.search(criteria, firstPage);

            ArgumentCaptor<String> hql = ArgumentCaptor.forClass(String.class);
            verify(panacheRepository).find(hql.capture(), any(Sort.class), paramsCaptor.capture());
            assertEquals("lower(name) like :name and lower(category) = :category"
                    + " and price >= :minPrice and price <= :maxPrice and active = :active", hql.getValue());
            assertEquals(Map.of(
                    "name", "%mouse%",
                    "category", "peripherals",
                    "minPrice", new BigDecimal("10"),
                    "maxPrice", new BigDecimal("40"),
                    "active", true), paramsCaptor.getValue());
        }

        @Test
        void single_criterion_produces_single_condition() {
            when(panacheRepository.find(anyString(), any(Sort.class), anyMap())).thenReturn(query);
            stubQueryResult(List.of(), 0);

            adapter.search(new ProductSearchCriteria(null, null, null, null, false), firstPage);

            verify(panacheRepository).find(eq("active = :active"),
                    any(Sort.class), paramsCaptor.capture());
            assertEquals(Map.of("active", false), paramsCaptor.getValue());
        }

        @Test
        void desc_direction_on_whitelisted_field() {
            when(panacheRepository.findAll(any(Sort.class))).thenReturn(query);
            stubQueryResult(List.of(), 0);

            adapter.search(new ProductSearchCriteria(null, null, null, null, null),
                    new PageRequest(0, 20, "price", SortDirection.DESC));

            verify(panacheRepository).findAll(sortCaptor.capture());
            assertEquals(List.of("price Descending", "id Ascending"), columns(sortCaptor.getValue()));
        }

        @Test
        void unknown_sort_field_falls_back_to_id() {
            when(panacheRepository.findAll(any(Sort.class))).thenReturn(query);
            stubQueryResult(List.of(), 0);

            adapter.search(new ProductSearchCriteria(null, null, null, null, null),
                    new PageRequest(0, 20, "description; drop table product", SortDirection.ASC));

            verify(panacheRepository).findAll(sortCaptor.capture());
            assertEquals(List.of("id Ascending", "id Ascending"), columns(sortCaptor.getValue()));
        }

        @Test
        void applies_page_and_maps_rows_with_total() {
            when(panacheRepository.findAll(any(Sort.class))).thenReturn(query);
            stubQueryResult(List.of(entity(1L, "A-1", "Mouse"), entity(2L, "A-2", "Tastiera")), 42);

            PageResult<Product> page = adapter.search(new ProductSearchCriteria(null, null, null, null, null),
                    new PageRequest(2, 10, "name", SortDirection.ASC));

            verify(query).page(pageCaptor.capture());
            assertEquals(2, pageCaptor.getValue().index);
            assertEquals(10, pageCaptor.getValue().size);

            assertEquals(42, page.totalElements());
            assertEquals(5, page.totalPages());
            assertEquals(2, page.page());
            assertEquals(List.of("A-1", "A-2"), page.content().stream().map(Product::getSku).toList());
            assertEquals(T0, page.content().get(0).getCreatedAt());
        }
    }

    @Nested
    @DisplayName("save")
    class Save {

        @Test
        void insert_persists_new_entity_and_returns_generated_id() {
            doAnswer(inv -> {
                inv.getArgument(0, ProductEntity.class).setId(10L); // simula l'IDENTITY del DB
                return null;
            }).when(panacheRepository).persist(any(ProductEntity.class));

            Product saved = adapter.save(product(null, T0, T0));

            verify(panacheRepository).persist(entityCaptor.capture());
            verify(panacheRepository).flush();
            verify(panacheRepository, never()).findByIdOptional(any());

            ProductEntity persisted = entityCaptor.getValue();
            assertEquals("SKU-1", persisted.getSku());
            assertEquals(new BigDecimal("29.90"), persisted.getPrice());
            assertFalse(persisted.isActive());
            assertEquals(T0, persisted.getCreatedAt());

            assertEquals(10L, saved.getId());
            assertEquals("Mouse", saved.getName());
        }

        @Test
        void update_copies_state_on_managed_entity_and_keeps_created_at() {
            ProductEntity managed = entity(3L, "OLD", "Vecchio");
            when(panacheRepository.findByIdOptional(3L)).thenReturn(Optional.of(managed));

            Product saved = adapter.save(product(3L, T1, T1));

            verify(panacheRepository, never()).persist(any(ProductEntity.class));
            verify(panacheRepository).flush();

            assertEquals(3L, managed.getId());
            assertEquals("SKU-1", managed.getSku());
            assertEquals("Mouse", managed.getName());
            assertEquals(3, managed.getStock());
            assertEquals(T0, managed.getCreatedAt());
            assertEquals(T1, managed.getUpdatedAt());
            assertEquals(T0, saved.getCreatedAt());
        }

        @Test
        void update_of_missing_entity_throws_and_does_not_flush() {
            when(panacheRepository.findByIdOptional(99L)).thenReturn(Optional.empty());

            var ex = assertThrows(ProductNotFoundException.class, () -> adapter.save(product(99L, T0, T0)));

            assertEquals(99L, ex.getProductId());
            verify(panacheRepository, never()).flush();
        }
    }

    @Nested
    @DisplayName("findById / existsBySku / deleteById")
    class Lookup {

        @Test
        void find_by_id_maps_entity() {
            when(panacheRepository.findByIdOptional(1L)).thenReturn(Optional.of(entity(1L, "A-1", "Mouse")));

            Product product = adapter.findById(1L).orElseThrow();

            assertEquals(1L, product.getId());
            assertEquals("A-1", product.getSku());
            assertEquals("desc Mouse", product.getDescription());
        }

        @Test
        void find_by_id_missing_returns_empty() {
            when(panacheRepository.findByIdOptional(1L)).thenReturn(Optional.empty());

            assertTrue(adapter.findById(1L).isEmpty());
        }

        @Test
        void exists_by_sku_counts_matching_rows() {
            when(panacheRepository.count("sku", "A-1")).thenReturn(1L);
            when(panacheRepository.count("sku", "NOPE")).thenReturn(0L);

            assertTrue(adapter.existsBySku("A-1"));
            assertFalse(adapter.existsBySku("NOPE"));
        }

        @Test
        void delete_by_id_delegates_result() {
            when(panacheRepository.deleteById(1L)).thenReturn(true);
            when(panacheRepository.deleteById(2L)).thenReturn(false);

            assertTrue(adapter.deleteById(1L));
            assertFalse(adapter.deleteById(2L));
        }

        @Test
        void entity_without_description_maps_to_null() {
            ProductEntity e = entity(1L, "A-1", "Mouse");
            e.setDescription(null);
            when(panacheRepository.findByIdOptional(1L)).thenReturn(Optional.of(e));

            assertNull(adapter.findById(1L).orElseThrow().getDescription());
        }
    }
}
