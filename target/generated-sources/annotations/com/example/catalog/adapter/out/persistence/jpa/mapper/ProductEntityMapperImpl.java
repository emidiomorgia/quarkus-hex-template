package com.example.catalog.adapter.out.persistence.jpa.mapper;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.domain.model.Product;
import jakarta.enterprise.context.ApplicationScoped;
import javax.annotation.processing.Generated;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-19T15:22:51+0100",
    comments = "version: 1.6.3, compiler: javac, environment: Java 27.0.1.1 (Eclipse Adoptium)"
)
@ApplicationScoped
public class ProductEntityMapperImpl implements ProductEntityMapper {

    @Override
    public Product toDomain(ProductEntity entity) {
        if ( entity == null ) {
            return null;
        }

        Product product = new Product();

        product.setId( entity.getId() );
        product.setSku( entity.getSku() );
        product.setName( entity.getName() );
        product.setDescription( entity.getDescription() );
        product.setCategory( entity.getCategory() );
        product.setPrice( entity.getPrice() );
        product.setStock( entity.getStock() );
        product.setActive( entity.isActive() );
        product.setCreatedAt( entity.getCreatedAt() );
        product.setUpdatedAt( entity.getUpdatedAt() );

        return product;
    }

    @Override
    public void copyToEntity(Product product, ProductEntity entity) {
        if ( product == null ) {
            return;
        }

        entity.setSku( product.getSku() );
        entity.setName( product.getName() );
        entity.setDescription( product.getDescription() );
        entity.setCategory( product.getCategory() );
        entity.setPrice( product.getPrice() );
        entity.setStock( product.getStock() );
        entity.setActive( product.isActive() );
        entity.setUpdatedAt( product.getUpdatedAt() );

        initCreatedAt( product, entity );
    }
}
