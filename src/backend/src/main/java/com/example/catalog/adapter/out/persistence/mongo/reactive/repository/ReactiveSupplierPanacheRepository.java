package com.example.catalog.adapter.out.persistence.mongo.reactive.repository;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import io.quarkus.mongodb.panache.reactive.ReactivePanacheMongoRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import org.bson.types.ObjectId;

/** Repository tecnico MongoDB Panache reattivo: stessa collection "supplier" dello stack bloccante. */
@ApplicationScoped
public class ReactiveSupplierPanacheRepository implements ReactivePanacheMongoRepositoryBase<SupplierDocument, ObjectId> {
}
