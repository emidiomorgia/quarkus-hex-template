package com.example.catalog.application.mapper;

import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.domain.model.Product;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import javax.annotation.processing.Generated;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-19T15:22:51+0100",
    comments = "version: 1.6.3, compiler: javac, environment: Java 27.0.1.1 (Eclipse Adoptium)"
)
@ApplicationScoped
public class ProductCommandMapperImpl implements ProductCommandMapper {

    @Override
    public Product toNewProduct(CreateProductCommand command, Instant now) {
        if ( command == null && now == null ) {
            return null;
        }

        Product product = new Product();

        if ( command != null ) {
            product.setSku( command.sku() );
            product.setName( command.name() );
            product.setDescription( command.description() );
            product.setCategory( command.category() );
            product.setPrice( command.price() );
            product.setStock( command.stock() );
            product.setActive( command.active() );
        }
        if ( now != null ) {
            product.setCreatedAt( now );
            product.setUpdatedAt( now );
        }

        return product;
    }

    @Override
    public void replace(ReplaceProductCommand command, Instant now, Product product) {
        if ( command == null && now == null ) {
            return;
        }

        if ( command != null ) {
            product.setSku( command.sku() );
            product.setName( command.name() );
            product.setDescription( command.description() );
            product.setCategory( command.category() );
            product.setPrice( command.price() );
            product.setStock( command.stock() );
            product.setActive( command.active() );
        }
        product.setUpdatedAt( now );
    }

    @Override
    public void patch(PatchProductCommand command, Instant now, Product product) {
        if ( command == null && now == null ) {
            return;
        }

        if ( command != null ) {
            if ( command.sku() != null ) {
                product.setSku( command.sku() );
            }
            if ( command.name() != null ) {
                product.setName( command.name() );
            }
            if ( command.description() != null ) {
                product.setDescription( command.description() );
            }
            if ( command.category() != null ) {
                product.setCategory( command.category() );
            }
            if ( command.price() != null ) {
                product.setPrice( command.price() );
            }
            if ( command.stock() != null ) {
                product.setStock( command.stock() );
            }
            if ( command.active() != null ) {
                product.setActive( command.active() );
            }
        }
        if ( now != null ) {
            product.setUpdatedAt( now );
        }
    }
}
