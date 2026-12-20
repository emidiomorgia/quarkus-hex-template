package com.example.catalog.application.handler;

import com.example.catalog.application.command.ImportProductCommand;
import com.example.catalog.application.mapper.ProductCommandMapper;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.application.service.InMemoryProductRepository;
import com.example.catalog.application.service.MutableClock;
import com.example.catalog.application.service.RecordingProductEventPublisher;
import com.example.catalog.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit test dell'handler: stessi fake degli application service, niente Kafka ne' database. */
class ProductImportedHandlerTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    private InMemoryProductRepository repository;
    private RecordingProductEventPublisher publisher;
    private ProductImportedHandler handler;

    @BeforeEach
    void setUp() {
        repository = new InMemoryProductRepository();
        publisher = new RecordingProductEventPublisher();
        handler = new ProductImportedHandler(
                repository, Mappers.getMapper(ProductCommandMapper.class), publisher, new MutableClock(T0));
    }

    private static ImportProductCommand command(String sku, String name) {
        return new ImportProductCommand(UUID.randomUUID(), sku, name, "desc", "peripherals",
                new BigDecimal("19.90"), 7, true);
    }

    private Product onlyProduct() {
        var page = repository.search(new ProductSearchCriteria(null, null, null, null, null),
                new PageRequest(0, 10, "id", SortDirection.ASC));
        assertEquals(1, page.content().size());
        return page.content().getFirst();
    }

    @Test
    void saves_product_mapped_from_command() {
        handler.handle(command("SKU-1", "Mouse"));

        Product saved = onlyProduct();
        assertNotNull(saved.getId());
        assertEquals("SKU-1", saved.getSku());
        assertEquals("Mouse", saved.getName());
        assertEquals("peripherals", saved.getCategory());
        assertEquals(0, new BigDecimal("19.90").compareTo(saved.getPrice()));
        assertEquals(7, saved.getStock());
        assertTrue(saved.isActive());
        assertEquals(T0, saved.getCreatedAt());
        assertEquals(T0, saved.getUpdatedAt());
    }

    @Test
    void publishes_created_event_for_persisted_product() {
        handler.handle(command("SKU-1", "Mouse"));

        assertEquals(1, publisher.created().size());
        assertEquals(onlyProduct().getId(), publisher.created().getFirst().getId());
    }

    @Test
    void existing_sku_is_ignored_without_saving_or_publishing() {
        handler.handle(command("SKU-1", "Mouse"));

        handler.handle(command("SKU-1", "Altro nome"));

        assertEquals(1, repository.size());
        assertEquals("Mouse", onlyProduct().getName());
        assertEquals(1, publisher.created().size());
    }
}
