package com.example.catalog.application.mapper;

import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.domain.model.Supplier;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.processing.Generated;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-19T15:22:51+0100",
    comments = "version: 1.6.3, compiler: javac, environment: Java 27.0.1.1 (Eclipse Adoptium)"
)
@ApplicationScoped
public class SupplierResultMapperImpl implements SupplierResultMapper {

    @Override
    public SupplierResult toResult(Supplier supplier) {
        if ( supplier == null ) {
            return null;
        }

        String id = null;
        String code = null;
        String name = null;
        String email = null;
        String country = null;
        List<String> categories = null;
        boolean active = false;
        Instant createdAt = null;
        Instant updatedAt = null;

        id = supplier.getId();
        code = supplier.getCode();
        name = supplier.getName();
        email = supplier.getEmail();
        country = supplier.getCountry();
        List<String> list = supplier.getCategories();
        if ( list != null ) {
            categories = new ArrayList<String>( list );
        }
        active = supplier.isActive();
        createdAt = supplier.getCreatedAt();
        updatedAt = supplier.getUpdatedAt();

        SupplierResult supplierResult = new SupplierResult( id, code, name, email, country, categories, active, createdAt, updatedAt );

        return supplierResult;
    }
}
