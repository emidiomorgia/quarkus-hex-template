package com.example.catalog.adapter.out.persistence.mongo.mapper;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import com.example.catalog.domain.model.Supplier;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.processing.Generated;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-19T15:22:51+0100",
    comments = "version: 1.6.3, compiler: javac, environment: Java 27.0.1.1 (Eclipse Adoptium)"
)
@ApplicationScoped
public class SupplierDocumentMapperImpl implements SupplierDocumentMapper {

    @Override
    public Supplier toDomain(SupplierDocument document) {
        if ( document == null ) {
            return null;
        }

        Supplier supplier = new Supplier();

        supplier.setId( objectIdToString( document.getId() ) );
        supplier.setCode( document.getCode() );
        supplier.setName( document.getName() );
        supplier.setEmail( document.getEmail() );
        supplier.setCountry( document.getCountry() );
        List<String> list = document.getCategories();
        if ( list != null ) {
            supplier.setCategories( new ArrayList<String>( list ) );
        }
        supplier.setActive( document.isActive() );
        supplier.setCreatedAt( document.getCreatedAt() );
        supplier.setUpdatedAt( document.getUpdatedAt() );

        return supplier;
    }

    @Override
    public void copyToDocument(Supplier supplier, SupplierDocument document) {
        if ( supplier == null ) {
            return;
        }

        document.setCode( supplier.getCode() );
        document.setName( supplier.getName() );
        document.setEmail( supplier.getEmail() );
        document.setCountry( supplier.getCountry() );
        if ( document.getCategories() != null ) {
            List<String> list = supplier.getCategories();
            if ( list != null ) {
                document.getCategories().clear();
                document.getCategories().addAll( list );
            }
            else {
                document.setCategories( null );
            }
        }
        else {
            List<String> list = supplier.getCategories();
            if ( list != null ) {
                document.setCategories( new ArrayList<String>( list ) );
            }
        }
        document.setActive( supplier.isActive() );
        document.setUpdatedAt( supplier.getUpdatedAt() );

        initCreatedAt( supplier, document );
    }
}
