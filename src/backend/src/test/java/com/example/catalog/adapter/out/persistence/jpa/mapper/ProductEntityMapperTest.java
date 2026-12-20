package com.example.catalog.adapter.out.persistence.jpa.mapper;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductEntityMapperTest {

    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant UPDATED = Instant.parse("2026-02-01T00:00:00Z");

    private final ProductEntityMapper mapper = Mappers.getMapper(ProductEntityMapper.class);

    @Test
    void copy_to_new_entity_and_back() {
        var product = new Product(null, "SKU-1", "Mouse", "d", "peripherals",
                new BigDecimal("19.90"), 7, true, CREATED, CREATED);
        var entity = new ProductEntity();

        mapper.copyToEntity(product, entity);
        entity.setId(10L); // simula l'id generato dal DB
        Product back = mapper.toDomain(entity);

        assertEquals(10L, back.getId());
        assertEquals("SKU-1", back.getSku());
        assertEquals(new BigDecimal("19.90"), back.getPrice());
        assertEquals(7, back.getStock());
        assertEquals(CREATED, back.getCreatedAt());
    }

    @Test
    void copy_to_existing_entity_preserves_id_and_created_at() {
        var entity = new ProductEntity();
        entity.setId(3L);
        entity.setCreatedAt(CREATED);

        var product = new Product(3L, "SKU-2", "Tastiera", null, "peripherals",
                new BigDecimal("49.90"), 1, false, UPDATED, UPDATED);
        mapper.copyToEntity(product, entity);

        assertEquals(3L, entity.getId());
        assertEquals(CREATED, entity.getCreatedAt());
        assertEquals(UPDATED, entity.getUpdatedAt());
        assertNull(entity.getDescription());
    }
}
