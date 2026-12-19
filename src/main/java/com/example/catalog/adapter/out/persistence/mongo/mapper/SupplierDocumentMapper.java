package com.example.catalog.adapter.out.persistence.mongo.mapper;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import com.example.catalog.domain.model.Supplier;
import org.bson.types.ObjectId;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * Traduzione SupplierDocument &lt;-&gt; Supplier, inclusa la conversione
 * ObjectId &lt;-&gt; String dell'identificativo.
 */
@Mapper
public interface SupplierDocumentMapper {

    Supplier toDomain(SupplierDocument document);

    /** Copia lo stato del modello sul documento (id escluso; createdAt solo al primo salvataggio). */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void copyToDocument(Supplier supplier, @MappingTarget SupplierDocument document);

    @AfterMapping
    default void initCreatedAt(Supplier supplier, @MappingTarget SupplierDocument document) {
        if (document.getCreatedAt() == null) {
            document.setCreatedAt(supplier.getCreatedAt());
        }
    }

    default String objectIdToString(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
