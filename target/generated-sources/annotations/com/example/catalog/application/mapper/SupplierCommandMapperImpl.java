package com.example.catalog.application.mapper;

import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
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
public class SupplierCommandMapperImpl implements SupplierCommandMapper {

    @Override
    public Supplier toNewSupplier(CreateSupplierCommand command, Instant now) {
        if ( command == null && now == null ) {
            return null;
        }

        Supplier supplier = new Supplier();

        if ( command != null ) {
            supplier.setCode( command.code() );
            supplier.setName( command.name() );
            supplier.setEmail( command.email() );
            supplier.setCountry( command.country() );
            List<String> list = command.categories();
            if ( list != null ) {
                supplier.setCategories( new ArrayList<String>( list ) );
            }
            supplier.setActive( command.active() );
        }
        if ( now != null ) {
            supplier.setCreatedAt( now );
            supplier.setUpdatedAt( now );
        }

        return supplier;
    }

    @Override
    public void replace(ReplaceSupplierCommand command, Instant now, Supplier supplier) {
        if ( command == null && now == null ) {
            return;
        }

        if ( command != null ) {
            supplier.setCode( command.code() );
            supplier.setName( command.name() );
            supplier.setEmail( command.email() );
            supplier.setCountry( command.country() );
            if ( supplier.getCategories() != null ) {
                List<String> list = command.categories();
                if ( list != null ) {
                    supplier.getCategories().clear();
                    supplier.getCategories().addAll( list );
                }
                else {
                    supplier.setCategories( null );
                }
            }
            else {
                List<String> list = command.categories();
                if ( list != null ) {
                    supplier.setCategories( new ArrayList<String>( list ) );
                }
            }
            supplier.setActive( command.active() );
        }
        supplier.setUpdatedAt( now );
    }

    @Override
    public void patch(PatchSupplierCommand command, Instant now, Supplier supplier) {
        if ( command == null && now == null ) {
            return;
        }

        if ( command != null ) {
            if ( command.code() != null ) {
                supplier.setCode( command.code() );
            }
            if ( command.name() != null ) {
                supplier.setName( command.name() );
            }
            if ( command.email() != null ) {
                supplier.setEmail( command.email() );
            }
            if ( command.country() != null ) {
                supplier.setCountry( command.country() );
            }
            if ( supplier.getCategories() != null ) {
                List<String> list = command.categories();
                if ( list != null ) {
                    supplier.getCategories().clear();
                    supplier.getCategories().addAll( list );
                }
            }
            else {
                List<String> list = command.categories();
                if ( list != null ) {
                    supplier.setCategories( new ArrayList<String>( list ) );
                }
            }
            if ( command.active() != null ) {
                supplier.setActive( command.active() );
            }
        }
        if ( now != null ) {
            supplier.setUpdatedAt( now );
        }
    }
}
