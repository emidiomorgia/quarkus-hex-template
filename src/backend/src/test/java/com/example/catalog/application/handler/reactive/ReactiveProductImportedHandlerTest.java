package com.example.catalog.application.handler.reactive;

import com.example.catalog.application.command.ImportProductCommand;
import com.example.catalog.application.mapper.ProductCommandMapper;
import com.example.catalog.application.service.MutableClock;
import com.example.catalog.application.service.reactive.InMemoryReactiveProductRepository;
import com.example.catalog.application.service.reactive.RecordingReactiveProductEventPublisher;
import com.example.catalog.application.service.reactive.RecordingReactiveTransactions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Unit test dell'handler reattivo: stessi casi di {@code ProductImportedHandlerTest}, piu' l'ordine commit/publish. */
class ReactiveProductImportedHandlerTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    private List<String> events;
    private InMemoryReactiveProductRepository repository;
    private RecordingReactiveProductEventPublisher publisher;
    private ReactiveProductImportedHandler handler;

    @BeforeEach
    void setUp() {
        events = new ArrayList<>();
        repository = new InMemoryReactiveProductRepository();
        publisher = new RecordingReactiveProductEventPublisher(events);
        handler = new ReactiveProductImportedHandler(repository, new RecordingReactiveTransactions(events),
                Mappers.getMapper(ProductCommandMapper.class), publisher, new MutableClock(T0));
    }

    private void handle(String sku, String name) {
        handler.handle(new ImportProductCommand(UUID.randomUUID(), sku, name, "desc", "peripherals",
                new BigDecimal("19.90"), 7, true)).await().atMost(Duration.ofSeconds(5));
    }

    @Test
    void saves_product_and_publishes_after_commit() {
        handle("SKU-1", "Mouse");

        assertEquals(1, repository.size());
        assertEquals(List.of("commit", "publish:SKU-1"), events);
        assertEquals(T0, publisher.created().getFirst().getCreatedAt());
    }

    @Test
    void existing_sku_is_ignored_without_saving_or_publishing() {
        handle("SKU-1", "Mouse");
        events.clear();

        handle("SKU-1", "Altro nome");

        assertEquals(1, repository.size());
        assertEquals(List.of("commit"), events);
        assertEquals(1, publisher.created().size());
    }
}
