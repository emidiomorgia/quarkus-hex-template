package com.example.catalog.adapter.out.persistence.mongo;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoWriteException;
import com.mongodb.ServerAddress;
import com.mongodb.WriteError;
import org.bson.BsonDocument;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Filtri, ordinamento e conversioni condivisi dagli adapter MongoDB bloccante e reattivo. */
class SupplierQueriesTest {

    private static BsonDocument bson(Bson value) {
        return value.toBsonDocument(BsonDocument.class, MongoClientSettings.getDefaultCodecRegistry());
    }

    @Test
    void empty_criteria_gives_empty_filter() {
        assertEquals(new BsonDocument(), bson(SupplierQueries.toFilter(new SupplierSearchCriteria(null, null, null, null))));
    }

    @Test
    void category_and_country_are_equality_filters() {
        assertEquals(BsonDocument.parse("{$and: [{country: 'IT'}, {categories: 'audio'}]}"),
                bson(SupplierQueries.toFilter(new SupplierSearchCriteria(null, "IT", "audio", null))));
    }

    @Test
    void sort_falls_back_to_id() {
        assertEquals(BsonDocument.parse("{_id: 1, _id: 1}"),
                bson(SupplierQueries.toSort(new PageRequest(0, 1, "unknown", SortDirection.ASC))));
        assertEquals(BsonDocument.parse("{code: -1, _id: 1}"),
                bson(SupplierQueries.toSort(new PageRequest(0, 1, "code", SortDirection.DESC))));
    }

    @Test
    void invalid_object_id_is_empty() {
        assertTrue(SupplierQueries.toObjectId("nope").isEmpty());
        assertTrue(SupplierQueries.toObjectId(null).isEmpty());
        assertTrue(SupplierQueries.toObjectId("665f1c2e8a1b2c3d4e5f6789").isPresent());
    }

    @Test
    void recognises_duplicate_key_errors() {
        assertTrue(SupplierQueries.isDuplicateKey(new MongoWriteException(
                new WriteError(11000, "E11000 duplicate key", new BsonDocument()), new ServerAddress())));
        assertFalse(SupplierQueries.isDuplicateKey(new MongoWriteException(
                new WriteError(121, "validation failed", new BsonDocument()), new ServerAddress())));
        assertFalse(SupplierQueries.isDuplicateKey(new IllegalStateException()));
    }
}
