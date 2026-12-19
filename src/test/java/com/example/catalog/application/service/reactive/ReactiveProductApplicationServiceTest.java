package com.example.catalog.application.service.reactive;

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
import com.example.catalog.application.service.MutableClock;
import com.example.catalog.domain.exception.DuplicateSkuException;
import com.example.catalog.domain.exception.ProductNotFoundException;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.AssertSubscriber;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test del service reattivo: stessi casi di {@code ProductApplicationServiceTest}, con fake reattivi.
 * {@code await()} si sottoscrive e attende il risultato (va bene nei test, mai nel codice applicativo);
 * {@link UniAssertSubscriber} e {@link AssertSubscriber} verificano fallimenti e flussi senza bloccare.
 */
class ReactiveProductApplicationServiceTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    private List<String> events;
    private InMemoryReactiveProductRepository repository;
    private RecordingReactiveProductEventPublisher publisher;
    private MutableClock clock;
    private ReactiveProductApplicationService service;

    @BeforeEach
    void setUp() {
        events = new ArrayList<>();
        repository = new InMemoryReactiveProductRepository();
        publisher = new RecordingReactiveProductEventPublisher(events);
        clock = new MutableClock(T0);
        service = new ReactiveProductApplicationService(
                repository,
                new RecordingReactiveTransactions(events),
                Mappers.getMapper(ProductCommandMapper.class),
                Mappers.getMapper(ProductResultMapper.class),
                publisher,
                clock);
    }

    private static <T> T await(Uni<T> uni) {
        return uni.await().atMost(Duration.ofSeconds(5));
    }

    private ProductResult createSample(String sku, String name, String category, String price, boolean active) {
        return await(service.create(new CreateProductCommand(
                sku, name, "desc " + name, category, new BigDecimal(price), 10, active)));
    }

    @Test
    void nothing_happens_until_subscription() {
        Uni<ProductResult> pending = service.create(new CreateProductCommand(
                "SKU-1", "Mouse", null, "peripherals", BigDecimal.ONE, 1, true));

        assertEquals(0, repository.size());
        assertTrue(events.isEmpty());

        await(pending);
        assertEquals(1, repository.size());
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void assigns_id_and_timestamps() {
            ProductResult result = createSample("SKU-1", "Mouse", "peripherals", "19.90", true);

            assertNotNull(result.id());
            assertEquals("SKU-1", result.sku());
            assertEquals(T0, result.createdAt());
            assertEquals(T0, result.updatedAt());
            assertEquals(1, repository.size());
        }

        @Test
        void publishes_only_after_commit() {
            createSample("SKU-1", "Mouse", "peripherals", "19.90", true);

            assertEquals(List.of("commit", "publish:SKU-1"), events);
            assertEquals(1, publisher.created().size());
        }

        @Test
        void rejects_duplicate_sku_with_rollback_and_no_event() {
            createSample("SKU-1", "Mouse", "peripherals", "19.90", true);
            events.clear();

            service.create(new CreateProductCommand("SKU-1", "Altro", null, "peripherals", BigDecimal.ONE, 1, true))
                    .subscribe().withSubscriber(UniAssertSubscriber.create())
                    .awaitFailure()
                    .assertFailedWith(DuplicateSkuException.class);

            assertEquals(List.of("rollback"), events);
            assertEquals(1, repository.size());
            assertEquals(1, publisher.created().size());
        }
    }

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returns_existing_product() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();

            assertEquals("Mouse", await(service.getById(new GetProductByIdQuery(id))).name());
        }

        @Test
        void fails_when_missing() {
            assertThrows(ProductNotFoundException.class, () -> await(service.getById(new GetProductByIdQuery(99L))));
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

            ProductResult result = await(service.replace(new ReplaceProductCommand(
                    id, "SKU-1B", "Mouse Pro", null, "gaming", new BigDecimal("39.90"), 3, false)));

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

            ProductResult result = await(service.replace(new ReplaceProductCommand(
                    id, "SKU-1", "Mouse 2", "d", "peripherals", new BigDecimal("20.00"), 1, true)));

            assertEquals("Mouse 2", result.name());
        }

        @Test
        void rejects_sku_of_another_product() {
            createSample("SKU-1", "Mouse", "peripherals", "19.90", true);
            Long id2 = createSample("SKU-2", "Tastiera", "peripherals", "49.90", true).id();

            assertThrows(DuplicateSkuException.class, () -> await(service.replace(new ReplaceProductCommand(
                    id2, "SKU-1", "Tastiera", "d", "peripherals", new BigDecimal("49.90"), 1, true))));
        }

        @Test
        void fails_when_missing() {
            assertThrows(ProductNotFoundException.class, () -> await(service.replace(new ReplaceProductCommand(
                    42L, "X", "X", null, "c", BigDecimal.ONE, 1, true))));
        }

        @Test
        void does_not_publish() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();

            await(service.replace(new ReplaceProductCommand(
                    id, "SKU-1", "Mouse 2", "d", "peripherals", new BigDecimal("20.00"), 1, true)));

            assertEquals(1, publisher.created().size());
        }
    }

    @Nested
    @DisplayName("patch (PATCH)")
    class Patch {

        @Test
        void changes_only_provided_fields() {
            ProductResult original = createSample("SKU-1", "Mouse", "peripherals", "19.90", true);
            clock.set(T0.plusSeconds(5));

            ProductResult result = await(service.patch(new PatchProductCommand(
                    original.id(), null, null, null, null, new BigDecimal("14.90"), null, false)));

            assertEquals(original.sku(), result.sku());
            assertEquals(original.name(), result.name());
            assertEquals(original.stock(), result.stock());
            assertEquals(0, new BigDecimal("14.90").compareTo(result.price()));
            assertFalse(result.active());
            assertEquals(T0.plusSeconds(5), result.updatedAt());
        }

        @Test
        void rejects_sku_of_another_product() {
            createSample("SKU-1", "Mouse", "peripherals", "19.90", true);
            Long id2 = createSample("SKU-2", "Tastiera", "peripherals", "49.90", true).id();

            assertThrows(DuplicateSkuException.class, () -> await(service.patch(new PatchProductCommand(
                    id2, "SKU-1", null, null, null, null, null, null))));
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void removes_product() {
            Long id = createSample("SKU-1", "Mouse", "peripherals", "19.90", true).id();

            await(service.delete(new DeleteProductCommand(id)));

            assertEquals(0, repository.size());
        }

        @Test
        void fails_when_missing() {
            assertThrows(ProductNotFoundException.class, () -> await(service.delete(new DeleteProductCommand(7L))));
        }
    }

    @Nested
    @DisplayName("search e stream")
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
            PageResult<ProductResult> page = await(service.search(new SearchProductsQuery(
                    "mouse", "PERIPHERALS", new BigDecimal("10"), new BigDecimal("40"), true,
                    0, 20, "price", SortDirection.DESC)));

            assertEquals(2, page.totalElements());
            assertEquals("A-2", page.content().get(0).sku());
            assertEquals("A-1", page.content().get(1).sku());
        }

        @Test
        void paginates() {
            PageResult<ProductResult> page = await(service.search(new SearchProductsQuery(
                    null, null, null, null, null, 1, 3, "sku", SortDirection.ASC)));

            assertEquals(4, page.totalElements());
            assertEquals(2, page.totalPages());
            assertEquals("A-4", page.content().get(0).sku());
        }

        @Test
        void stream_emits_all_matching_items_in_order_ignoring_pagination() {
            var subscriber = service.stream(new SearchProductsQuery(
                            null, "peripherals", null, null, null, 0, 1, "price", SortDirection.ASC))
                    .subscribe().withSubscriber(AssertSubscriber.create(Long.MAX_VALUE));

            subscriber.awaitCompletion();
            assertEquals(List.of("A-4", "A-1", "A-2"),
                    subscriber.getItems().stream().map(ProductResult::sku).toList());
        }
    }
}
