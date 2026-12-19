package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.CreateProductRequest;
import com.example.catalog.adapter.in.rest.request.PatchProductRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceProductRequest;
import com.example.catalog.adapter.in.rest.request.SearchProductsRequest;
import com.example.catalog.adapter.in.rest.response.ProductResponse;
import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.query.SearchProductsQuery;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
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
public class ProductRestMapperImpl implements ProductRestMapper {

    @Override
    public SearchProductsQuery toQuery(SearchProductsRequest request) {
        if ( request == null ) {
            return null;
        }

        String name = null;
        String category = null;
        String sortBy = null;
        SortDirection direction = null;
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        Boolean active = null;
        int page = 0;
        int size = 0;

        name = blankToNull( request.getName() );
        category = blankToNull( request.getCategory() );
        sortBy = request.getSort();
        direction = toSortDirection( request.getDirection() );
        minPrice = request.getMinPrice();
        maxPrice = request.getMaxPrice();
        active = request.getActive();
        page = request.getPage();
        size = request.getSize();

        SearchProductsQuery searchProductsQuery = new SearchProductsQuery( name, category, minPrice, maxPrice, active, page, size, sortBy, direction );

        return searchProductsQuery;
    }

    @Override
    public CreateProductCommand toCommand(CreateProductRequest request) {
        if ( request == null ) {
            return null;
        }

        String sku = null;
        String name = null;
        String category = null;
        String description = null;
        BigDecimal price = null;
        int stock = 0;
        boolean active = false;

        sku = trim( request.sku() );
        name = trim( request.name() );
        category = trim( request.category() );
        description = request.description();
        price = request.price();
        if ( request.stock() != null ) {
            stock = request.stock();
        }
        if ( request.active() != null ) {
            active = request.active();
        }

        CreateProductCommand createProductCommand = new CreateProductCommand( sku, name, description, category, price, stock, active );

        return createProductCommand;
    }

    @Override
    public ReplaceProductCommand toCommand(Long id, ReplaceProductRequest request) {
        if ( id == null && request == null ) {
            return null;
        }

        String sku = null;
        String name = null;
        String category = null;
        String description = null;
        BigDecimal price = null;
        int stock = 0;
        boolean active = false;
        if ( request != null ) {
            sku = trim( request.sku() );
            name = trim( request.name() );
            category = trim( request.category() );
            description = request.description();
            price = request.price();
            if ( request.stock() != null ) {
                stock = request.stock();
            }
            if ( request.active() != null ) {
                active = request.active();
            }
        }
        Long id1 = null;
        id1 = id;

        ReplaceProductCommand replaceProductCommand = new ReplaceProductCommand( id1, sku, name, description, category, price, stock, active );

        return replaceProductCommand;
    }

    @Override
    public PatchProductCommand toCommand(Long id, PatchProductRequest request) {
        if ( id == null && request == null ) {
            return null;
        }

        String sku = null;
        String name = null;
        String category = null;
        String description = null;
        BigDecimal price = null;
        Integer stock = null;
        Boolean active = null;
        if ( request != null ) {
            sku = trim( request.sku() );
            name = trim( request.name() );
            category = trim( request.category() );
            description = request.description();
            price = request.price();
            stock = request.stock();
            active = request.active();
        }
        Long id1 = null;
        id1 = id;

        PatchProductCommand patchProductCommand = new PatchProductCommand( id1, sku, name, description, category, price, stock, active );

        return patchProductCommand;
    }

    @Override
    public ProductResponse toResponse(ProductResult result) {
        if ( result == null ) {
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

        id = result.id();
        sku = result.sku();
        name = result.name();
        description = result.description();
        category = result.category();
        price = result.price();
        stock = result.stock();
        active = result.active();
        createdAt = result.createdAt();
        updatedAt = result.updatedAt();

        ProductResponse productResponse = new ProductResponse( id, sku, name, description, category, price, stock, active, createdAt, updatedAt );

        return productResponse;
    }

    @Override
    public List<ProductResponse> toResponses(List<ProductResult> results) {
        if ( results == null ) {
            return null;
        }

        List<ProductResponse> list = new ArrayList<ProductResponse>( results.size() );
        for ( ProductResult productResult : results ) {
            list.add( toResponse( productResult ) );
        }

        return list;
    }
}
