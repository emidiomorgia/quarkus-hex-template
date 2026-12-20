package com.example.catalog.adapter.out.persistence.mongo;

import com.example.catalog.adapter.out.persistence.mongo.repository.SupplierPanacheRepository;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import lombok.RequiredArgsConstructor;

/**
 * Equivalente MongoDB della migrazione Flyway: MongoDB non ha uno schema, ma gli
 * indici vanno creati. createIndex e' idempotente, quindi si esegue a ogni avvio.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class SupplierIndexInitializer {

    private final SupplierPanacheRepository panacheRepository;

    void onStart(@Observes StartupEvent event) {
        var collection = panacheRepository.mongoCollection();
        collection.createIndex(Indexes.ascending("code"),
                new IndexOptions().unique(true).name("uk_supplier_code"));
        collection.createIndex(Indexes.ascending("country"), new IndexOptions().name("idx_supplier_country"));
        collection.createIndex(Indexes.ascending("categories"), new IndexOptions().name("idx_supplier_categories"));
    }
}
