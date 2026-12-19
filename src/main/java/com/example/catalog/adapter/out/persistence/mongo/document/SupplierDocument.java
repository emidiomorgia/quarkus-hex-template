package com.example.catalog.adapter.out.persistence.mongo.document;

import io.quarkus.mongodb.panache.common.MongoEntity;
import lombok.Getter;
import lombok.Setter;
import org.bson.codecs.pojo.annotations.BsonId;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Documento MongoDB della collection {@code supplier}: dettaglio dell'adapter,
 * invisibile al core (equivalente di ProductEntity lato JPA).
 * <p>
 * Le categorie sono un array nel documento: nessuna tabella di join.
 */
@MongoEntity(collection = "supplier")
@Getter
@Setter
public class SupplierDocument {

    @BsonId
    private ObjectId id;
    private String code;
    private String name;
    private String email;
    private String country;
    private List<String> categories = new ArrayList<>();
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
