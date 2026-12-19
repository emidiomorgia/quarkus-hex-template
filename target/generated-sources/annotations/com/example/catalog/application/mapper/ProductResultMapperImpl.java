package com.example.catalog.application.mapper;

import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.domain.model.Product;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.Instant;
import javax.annotation.processing.Generated;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-19T15:22:51+0100",
    comments = "version: 1.6.3, compiler: javac, environment: Java 27.0.1.1 (Eclipse Adoptium)"
)
@ApplicationScoped
public class ProductResultMapperImpl implements ProductResultMapper {

    @Override
    public ProductResult toResult(Product product) {
        if ( product == null ) {
            return null;
        }

        Long id = null;
        String sku = null;
        String name = null;
        String description = null;
        String category = null;
        BigDecimal price = null;
        int stock = 0;
        boolean active = false;
        Instant createdAt = null;
        Instant updatedAt = null;

        id = product.getId();
        sku = product.getSku();
        name = product.getName();
        description = product.getDescription();
        category = product.getCategory();
        price = product.getPrice();
        stock = product.getStock();
        active = product.isActive();
        createdAt = product.getCreatedAt();
        updatedAt = product.getUpdatedAt();

        ProductResult productResult = new ProductResult( id, sku, name, description, category, price, stock, active, createdAt, updatedAt );

        return productResult;
    }
}
