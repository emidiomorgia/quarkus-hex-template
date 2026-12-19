package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.CreateSupplierRequest;
import com.example.catalog.adapter.in.rest.request.PatchSupplierRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceSupplierRequest;
import com.example.catalog.adapter.in.rest.request.SearchSuppliersRequest;
import com.example.catalog.adapter.in.rest.response.SupplierResponse;
import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.query.SearchSuppliersQuery;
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
public class SupplierRestMapperImpl implements SupplierRestMapper {

    @Override
    public SearchSuppliersQuery toQuery(SearchSuppliersRequest request) {
        if ( request == null ) {
            return null;
        }

        String name = null;
        String country = null;
        String category = null;
        String sortBy = null;
        SortDirection direction = null;
        Boolean active = null;
        int page = 0;
        int size = 0;

        name = blankToNull( request.getName() );
        country = upperOrNull( request.getCountry() );
        category = lowerOrNull( request.getCategory() );
        sortBy = request.getSort();
        direction = toSortDirection( request.getDirection() );
        active = request.getActive();
        page = request.getPage();
        size = request.getSize();

        SearchSuppliersQuery searchSuppliersQuery = new SearchSuppliersQuery( name, country, category, active, page, size, sortBy, direction );

        return searchSuppliersQuery;
    }

    @Override
    public CreateSupplierCommand toCommand(CreateSupplierRequest request) {
        if ( request == null ) {
            return null;
        }

        String code = null;
        String name = null;
        String email = null;
        String country = null;
        List<String> categories = null;
        boolean active = false;

        code = trim( request.code() );
        name = trim( request.name() );
        email = lowerOrNull( request.email() );
        country = upperOrNull( request.country() );
        categories = categoriesOrEmpty( request.categories() );
        if ( request.active() != null ) {
            active = request.active();
        }

        CreateSupplierCommand createSupplierCommand = new CreateSupplierCommand( code, name, email, country, categories, active );

        return createSupplierCommand;
    }

    @Override
    public ReplaceSupplierCommand toCommand(String id, ReplaceSupplierRequest request) {
        if ( id == null && request == null ) {
            return null;
        }

        String code = null;
        String name = null;
        String email = null;
        String country = null;
        List<String> categories = null;
        boolean active = false;
        if ( request != null ) {
            code = trim( request.code() );
            name = trim( request.name() );
            email = lowerOrNull( request.email() );
            country = upperOrNull( request.country() );
            categories = categoriesOrEmpty( request.categories() );
            if ( request.active() != null ) {
                active = request.active();
            }
        }
        String id1 = null;
        id1 = id;

        ReplaceSupplierCommand replaceSupplierCommand = new ReplaceSupplierCommand( id1, code, name, email, country, categories, active );

        return replaceSupplierCommand;
    }

    @Override
    public PatchSupplierCommand toCommand(String id, PatchSupplierRequest request) {
        if ( id == null && request == null ) {
            return null;
        }

        String code = null;
        String name = null;
        String email = null;
        String country = null;
        List<String> categories = null;
        Boolean active = null;
        if ( request != null ) {
            code = trim( request.code() );
            name = trim( request.name() );
            email = lowerOrNull( request.email() );
            country = upperOrNull( request.country() );
            categories = categoriesOrNull( request.categories() );
            active = request.active();
        }
        String id1 = null;
        id1 = id;

        PatchSupplierCommand patchSupplierCommand = new PatchSupplierCommand( id1, code, name, email, country, categories, active );

        return patchSupplierCommand;
    }

    @Override
    public SupplierResponse toResponse(SupplierResult result) {
        if ( result == null ) {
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

        id = result.id();
        code = result.code();
        name = result.name();
        email = result.email();
        country = result.country();
        List<String> list = result.categories();
        if ( list != null ) {
            categories = new ArrayList<String>( list );
        }
        active = result.active();
        createdAt = result.createdAt();
        updatedAt = result.updatedAt();

        SupplierResponse supplierResponse = new SupplierResponse( id, code, name, email, country, categories, active, createdAt, updatedAt );

        return supplierResponse;
    }

    @Override
    public List<SupplierResponse> toResponses(List<SupplierResult> results) {
        if ( results == null ) {
            return null;
        }

        List<SupplierResponse> list = new ArrayList<SupplierResponse>( results.size() );
        for ( SupplierResult supplierResult : results ) {
            list.add( toResponse( supplierResult ) );
        }

        return list;
    }
}
