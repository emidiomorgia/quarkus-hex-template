package com.example.catalog.adapter.out.persistence.jpa.mapper;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.domain.model.Product;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * Traduzione ProductEntity &lt;-&gt; Product. Implementazione generata da MapStruct
 * a compile-time e registrata come bean CDI.
 */
@Mapper
public interface ProductEntityMapper {

    Product toDomain(ProductEntity entity);

    /**
     * Copia lo stato del modello sull'entity. L'id e' gestito da JPA; createdAt
     * viene valorizzato solo alla prima scrittura (vedi {@link #initCreatedAt}).
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void copyToEntity(Product product, @MappingTarget ProductEntity entity);

    @AfterMapping
    default void initCreatedAt(Product product, @MappingTarget ProductEntity entity) {
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(product.getCreatedAt());
        }
    }
}
