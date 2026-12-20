package com.example.catalog.application.service;

import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.DeleteProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.mapper.ProductCommandMapper;
import com.example.catalog.application.mapper.ProductResultMapper;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.query.GetProductByIdQuery;
import com.example.catalog.application.query.SearchProductsQuery;
import com.example.catalog.domain.exception.DuplicateSkuException;
import com.example.catalog.domain.exception.ProductNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test dell'application service: nessun container, nessun DB, nessun mock framework.
 */
class ProductApplicationServiceTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    private InMemoryProductRepository repository;
    private MutableClock clock;
    private RecordingProductEventPublisher publisher;
    private ProductApplicationService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryProductRepository();
        clock = new MutableClock(T0);
        publisher = new RecordingProductEventPublisher();
        service = new ProductApplicationService(
                repository,
                Mappers.getMapper(ProductCommandMapper.class),
                Mappers.getMapper(ProductResultMapper.class),
                publisher,
                clock);
    }

    private ProductResult createSample(String sku, String name, String category, String price, boolean active) {
        return service.create(new CreateProductCommand(
                sku, name, "desc " + name, category, new BigDecimal(price), 10, active));
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void assigns_id_and_timestamps() {
            ProductResult result = createSample("SKU-1", "Mouse", "peripherals", "19.90", true);

            assertNotNull(result.id());
            assertEquals("SKU-1", result.sku());
            assertEquals(0, new BigDecimal("19.90").compareTo(result.price()));
            assertEquals(T0, result.createdAt());
            assertEquals(T0, result.updatedAt());
            assertEquals(1, repository.size());
        }

        @Test
        void rejects_duplicate_sku() {
            createSample("SKU-1", "Mouse", "peripherals", "19.90", true);

            var ex = assertThrows(DuplicateSkuException.class,
                    () -> createSample("SKU-1", "Altro", "peripherals", "5.00", true));
            assertEquals("SKU-1", ex.getSku());
            assertEquals(1, repository.size());
            assertEquals(1, publisher.created().size());
        }

        @Test
        void publishes_created_event_with_persisted_product() {
            ProductResult result = createSample("SKU-1", "Mouse", "peripherals", "19.90", true);

            assertEquals(1, publisher.created().size());
            var published = publisher.created().getFirst();
            assertEquals(result.id(), published.getId());
            assertEquals("SKU-1", published.getSku());
            assertEquals(T0, published.getCreatedAt());
        }
    }

    @Nested
    @DisplayName("integration event")
    class IntegrationEvent {

        @Test
        void replace_patch_and_delete_do_not_publish() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();

            service.replace(new ReplaceProductCommand(
                    id, "SKU-1", "Mouse 2", "d", "peripherals", new BigDecimal("20.00"), 1, true));
            service.patch(new PatchProductCommand(id, null, "Mouse 3", null, null, null, null, null));
            service.delete(new DeleteProductCommand(id));

            assertEquals(1, publisher.created().size());
        }
    }

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returns_existing_product() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();

            ProductResult result = service.getById(new GetProductByIdQuery(id));

            assertEquals("Mouse", result.name());
        }

        @Test
        void throws_when_missing() {
            assertThrows(ProductNotFoundException.class, () -> service.getById(new GetProductByIdQuery(99L)));
        }
    }

    @Nested
    @DisplayName("replace (PUT)")
    class Replace {

        @Test
        void overwrites_all_fields_and_updates_timestamp() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();
            Instant t1 = T0.plusSeconds(60);
            clock.set(t1);

            ProductResult result = service.replace(new ReplaceProductCommand(
                    id, "SKU-1B", "Mouse Pro", null, "gaming", new BigDecimal("39.90"), 3, false));

            assertEquals("SKU-1B", result.sku());
            assertEquals("Mouse Pro", result.name());
            assertNull(result.description());
            assertEquals("gaming", result.category());
            assertEquals(3, result.stock());
            assertFalse(result.active());
            assertEquals(T0, result.createdAt());
            assertEquals(t1, result.updatedAt());
        }

        @Test
        void keeping_own_sku_is_allowed() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();

            ProductResult result = service.replace(new ReplaceProductCommand(
                    id, "SKU-1", "Mouse 2", "d", "peripherals", new BigDecimal("20.00"), 1, true));

            assertEquals("Mouse 2", result.name());
        }

        @Test
        void rejects_sku_of_another_product() {
            createSample("SKU-1", "Mouse", "peripherals", "19.90", true);
            Long id2 = createSample("SKU-2", "Tastiera", "peripherals", "49.90", true).id();

            assertThrows(DuplicateSkuException.class, () -> service.replace(new ReplaceProductCommand(
                    id2, "SKU-1", "Tastiera", "d", "peripherals", new BigDecimal("49.90"), 1, true)));
        }

        @Test
        void throws_when_missing() {
            assertThrows(ProductNotFoundException.class, () -> service.replace(new ReplaceProductCommand(
                    42L, "X", "X", null, "c", BigDecimal.ONE, 1, true)));
        }
    }

    @Nested
    @DisplayName("patch (PATCH)")
    class Patch {

        @Test
        void changes_only_provided_fields() {
            ProductResult original = createSample("SKU-1", "Mouse", "peripherals", "19.90", true);
            clock.set(T0.plusSeconds(5));

            ProductResult result = service.patch(new PatchProductCommand(
                    original.id(), null, null, null, null, new BigDecimal("14.90"), null, false));

            assertEquals(original.sku(), result.sku());
            assertEquals(original.name(), result.name());
            assertEquals(original.description(), result.description());
            assertEquals(original.stock(), result.stock());
            assertEquals(0, new BigDecimal("14.90").compareTo(result.price()));
            assertFalse(result.active());
            assertEquals(T0.plusSeconds(5), result.updatedAt());
        }

        @Test
        void rejects_sku_of_another_product() {
            createSample("SKU-1", "Mouse", "peripherals", "19.90", true);
            Long id2 = createSample("SKU-2", "Tastiera", "peripherals", "49.90", true).id();

            assertThrows(DuplicateSkuException.class, () -> service.patch(new PatchProductCommand(
                    id2, "SKU-1", null, null, null, null, null, null)));
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void removes_product() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();

            service.delete(new DeleteProductCommand(id));

            assertEquals(0, repository.size());
        }

        @Test
        void throws_when_missing() {
            assertThrows(ProductNotFoundException.class, () -> service.delete(new DeleteProductCommand(7L)));
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @BeforeEach
        void seed() {
            createSample("A-1", "Mouse ottico", "peripherals", "15.00", true);
            createSample("A-2", "Mouse wireless", "peripherals", "35.00", true);
            createSample("A-3", "Monitor 27", "displays", "299.00", true);
            createSample("A-4", "Mouse vintage", "peripherals", "5.00", false);
        }

        @Test
        void filters_by_name_category_price_and_active() {
            PageResult<ProductResult> page = service.search(new SearchProductsQuery(
                    "mouse", "PERIPHERALS", new BigDecimal("10"), new BigDecimal("40"), true,
                    0, 20, "price", SortDirection.DESC));

            assertEquals(2, page.totalElements());
            assertEquals("A-2", page.content().get(0).sku());
            assertEquals("A-1", page.content().get(1).sku());
        }

        @Test
        void paginates() {
            PageResult<ProductResult> page = service.search(new SearchProductsQuery(
                    null, null, null, null, null, 1, 3, "sku", SortDirection.ASC));

            assertEquals(4, page.totalElements());
            assertEquals(2, page.totalPages());
            assertEquals(1, page.content().size());
            assertEquals("A-4", page.content().get(0).sku());
        }

        @Test
        void empty_result() {
            PageResult<ProductResult> page = service.search(new SearchProductsQuery(
                    "inesistente", null, null, null, null, 0, 20, "name", SortDirection.ASC));

            assertTrue(page.content().isEmpty());
            assertEquals(0, page.totalPages());
        }
    }
}
