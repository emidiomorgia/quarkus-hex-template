package com.example.catalog.adapter.out.persistence.mongo.repository;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Repository tecnico Panache MongoDB, usato solo dall'adapter.
 * Non va confuso con la port {@code SupplierRepository} dell'application layer.
 */
@ApplicationScoped
public class SupplierPanacheRepository implements PanacheMongoRepository<SupplierDocument> {
}
