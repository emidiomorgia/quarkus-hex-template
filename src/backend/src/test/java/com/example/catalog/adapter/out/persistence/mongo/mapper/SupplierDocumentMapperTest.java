package com.example.catalog.adapter.out.persistence.mongo.mapper;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import com.example.catalog.domain.model.Supplier;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;

class SupplierDocumentMapperTest {

    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant UPDATED = Instant.parse("2026-02-01T00:00:00Z");

    private final SupplierDocumentMapper mapper = Mappers.getMapper(SupplierDocumentMapper.class);

    @Test
    void copy_to_new_document_and_back_converts_object_id() {
        var supplier = new Supplier(null, "SUP-1", "Periferiche Srl", "a@b.it", "IT",
                new ArrayList<>(List.of("audio")), true, CREATED, CREATED);
        var document = new SupplierDocument();

        mapper.copyToDocument(supplier, document);
        ObjectId generated = new ObjectId();
        document.setId(generated); // simula l'ObjectId assegnato da MongoDB
        Supplier back = mapper.toDomain(document);

        assertEquals(generated.toHexString(), back.getId());
        assertEquals("SUP-1", back.getCode());
        assertEquals(List.of("audio"), back.getCategories());
        assertNotSame(document.getCategories(), back.getCategories());
        assertEquals(CREATED, back.getCreatedAt());
    }

    @Test
    void copy_to_existing_document_preserves_id_and_created_at() {
        ObjectId id = new ObjectId();
        var document = new SupplierDocument();
        document.setId(id);
        document.setCreatedAt(CREATED);
        document.setCategories(new ArrayList<>(List.of("old")));

        var supplier = new Supplier(id.toHexString(), "SUP-2", "Altro", "c@d.it", "FR",
                new ArrayList<>(List.of("new")), false, UPDATED, UPDATED);
        mapper.copyToDocument(supplier, document);

        assertEquals(id, document.getId());
        assertEquals(CREATED, document.getCreatedAt());
        assertEquals(UPDATED, document.getUpdatedAt());
        assertEquals(List.of("new"), document.getCategories());
    }

    @Test
    void null_object_id_maps_to_null() {
        assertNull(mapper.toDomain(new SupplierDocument()).getId());
    }
}
