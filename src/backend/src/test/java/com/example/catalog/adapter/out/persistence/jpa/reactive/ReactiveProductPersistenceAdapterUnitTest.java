package com.example.catalog.adapter.out.persistence.jpa.reactive;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.adapter.out.persistence.jpa.mapper.ProductEntityMapper;
import com.example.catalog.adapter.out.persistence.jpa.reactive.repository.ReactiveProductPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import io.quarkus.hibernate.reactive.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test dell'adapter reattivo: repository Panache reattivo mock che restituisce Uni, mapper reale.
 * {@code @WithSession} qui e' inerte (niente Quarkus): si verifica la logica dell'adapter, non la sessione.
 * Lo {@code stream} apre la sessione in modo programmatico ed e' coperto dai test di integrazione ed E2E.
 */
@ExtendWith(MockitoExtension.class)
class ReactiveProductPersistenceAdapterUnitTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T10:00:00Z");

    @Mock
    ReactiveProductPanacheRepository panacheRepository;
    @Mock
    PanacheQuery<ProductEntity> query;

    private ReactiveProductPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ReactiveProductPersistenceAdapter(panacheRepository, Mappers.getMapper(ProductEntityMapper.class));
    }

    private static <T> T await(Uni<T> uni) {
        return uni.await().atMost(Duration.ofSeconds(5));
    }

    private static ProductEntity entity(Long id, String sku) {
        var entity = new ProductEntity();
        entity.setId(id);
        entity.setSku(sku);
        entity.setName("Mouse");
        entity.setCategory("peripherals");
        entity.setPrice(new BigDecimal("19.90"));
        entity.setStock(3);
        entity.setActive(true);
        entity.setCreatedAt(T0);
        entity.setUpdatedAt(T0);
        return entity;
    }

    private static Product product(Long id, Instant updatedAt) {
        return new Product(id, "SKU-1", "Mouse Pro", "d", "peripherals", new BigDecimal("29.90"), 5, false, T1, updatedAt);
    }

    @Test
    void search_with_filters_uses_shared_hql_and_pages() {
        when(panacheRepository.find(anyString(), any(Sort.class), anyMap())).thenReturn(query);
        when(query.page(any(Page.class))).thenReturn(query);
        when(query.list()).thenReturn(Uni.createFrom().item(List.of(entity(1L, "SKU-1"))));
        when(query.count()).thenReturn(Uni.createFrom().item(21L));

        var page = await(adapter.search(new ProductSearchCriteria(null, "Peripherals", null, null, null),
                new PageRequest(2, 10, "name", SortDirection.ASC)));

        verify(panacheRepository).find(eq("lower(category) = :category"), any(Sort.class),
                eq(Map.<String, Object>of("category", "peripherals")));
        var pageCaptor = ArgumentCaptor.forClass(Page.class);
        verify(query).page(pageCaptor.capture());
        assertEquals(2, pageCaptor.getValue().index);
        assertEquals(10, pageCaptor.getValue().size);
        assertEquals(21, page.totalElements());
        assertEquals("SKU-1", page.content().getFirst().getSku());
    }

    @Test
    void search_without_filters_uses_find_all() {
        when(panacheRepository.findAll(any(Sort.class))).thenReturn(query);
        when(query.page(any(Page.class))).thenReturn(query);
        when(query.list()).thenReturn(Uni.createFrom().item(List.of()));
        when(query.count()).thenReturn(Uni.createFrom().item(0L));

        var page = await(adapter.search(new ProductSearchCriteria(null, null, null, null, null),
                new PageRequest(0, 20, null, SortDirection.ASC)));

        assertTrue(page.content().isEmpty());
        verify(panacheRepository, never()).find(anyString(), any(Sort.class), anyMap());
    }

    @Test
    void find_by_id_maps_entity_or_returns_empty() {
        when(panacheRepository.findById(1L)).thenReturn(Uni.createFrom().item(entity(1L, "SKU-1")));
        when(panacheRepository.findById(2L)).thenReturn(Uni.createFrom().nullItem());

        assertEquals("SKU-1", await(adapter.findById(1L)).orElseThrow().getSku());
        assertTrue(await(adapter.findById(2L)).isEmpty());
    }

    @Test
    void exists_by_sku_counts() {
        when(panacheRepository.count("sku", "SKU-1")).thenReturn(Uni.createFrom().item(1L));
        when(panacheRepository.count("sku", "SKU-2")).thenReturn(Uni.createFrom().item(0L));

        assertTrue(await(adapter.existsBySku("SKU-1")));
        assertEquals(false, await(adapter.existsBySku("SKU-2")));
    }

    @Test
    void save_new_product_persists_and_flushes() {
        when(panacheRepository.persistAndFlush(any(ProductEntity.class))).thenAnswer(invocation -> {
            ProductEntity persisted = invocation.getArgument(0);
            persisted.setId(42L);
            return Uni.createFrom().item(persisted);
        });

        Product saved = await(adapter.save(product(null, T1)));

        assertEquals(42L, saved.getId());
        assertEquals("Mouse Pro", saved.getName());
        assertEquals(T1, saved.getCreatedAt());
    }

    @Test
    void save_existing_product_updates_managed_entity_and_keeps_created_at() {
        var managed = entity(1L, "SKU-1");
        when(panacheRepository.findById(1L)).thenReturn(Uni.createFrom().item(managed));
        when(panacheRepository.flush()).thenReturn(Uni.createFrom().voidItem());

        Product saved = await(adapter.save(product(1L, T1)));

        verify(panacheRepository).flush();
        assertEquals("Mouse Pro", managed.getName());
        assertEquals(T0, saved.getCreatedAt());
        assertEquals(T1, saved.getUpdatedAt());
    }

    @Test
    void save_missing_product_fails_with_not_found() {
        when(panacheRepository.findById(9L)).thenReturn(Uni.createFrom().nullItem());

        assertThrows(ProductNotFoundException.class, () -> await(adapter.save(product(9L, T1))));
        verify(panacheRepository, never()).flush();
    }

    @Test
    void delete_delegates_to_repository() {
        Uni<Boolean> result = Uni.createFrom().item(true);
        when(panacheRepository.deleteById(1L)).thenReturn(result);

        assertSame(result, adapter.deleteById(1L));
    }
}
