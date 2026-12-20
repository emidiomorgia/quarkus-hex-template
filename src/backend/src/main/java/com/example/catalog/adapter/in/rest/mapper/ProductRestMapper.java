package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.CreateProductRequest;
import com.example.catalog.adapter.in.rest.request.PatchProductRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceProductRequest;
import com.example.catalog.adapter.in.rest.request.SearchProductsRequest;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.ProductResponse;
import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.DeleteProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.query.GetProductByIdQuery;
import com.example.catalog.application.query.SearchProductsQuery;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

/**
 * Traduzione tra il contratto HTTP (request/response) e il contratto
 * dell'application layer (command/query/result).
 * Implementazione generata da MapStruct e registrata come bean CDI.
 */
@Mapper
public interface ProductRestMapper {

    // ------------------------------------------------------- request -> input

    @Mapping(target = "name", qualifiedByName = "blankToNull")
    @Mapping(target = "category", qualifiedByName = "blankToNull")
    @Mapping(target = "sortBy", source = "sort")
    @Mapping(target = "direction", qualifiedByName = "toSortDirection")
    SearchProductsQuery toQuery(SearchProductsRequest request);

    default GetProductByIdQuery toQuery(Long id) {
        return new GetProductByIdQuery(id);
    }

    @Mapping(target = "sku", qualifiedByName = "trim")
    @Mapping(target = "name", qualifiedByName = "trim")
    @Mapping(target = "category", qualifiedByName = "trim")
    CreateProductCommand toCommand(CreateProductRequest request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "sku", source = "request.sku", qualifiedByName = "trim")
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "category", source = "request.category", qualifiedByName = "trim")
    ReplaceProductCommand toCommand(Long id, ReplaceProductRequest request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "sku", source = "request.sku", qualifiedByName = "trim")
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "category", source = "request.category", qualifiedByName = "trim")
    PatchProductCommand toCommand(Long id, PatchProductRequest request);

    default DeleteProductCommand toDeleteCommand(Long id) {
        return new DeleteProductCommand(id);
    }

    // ------------------------------------------------------ result -> output

    ProductResponse toResponse(ProductResult result);

    List<ProductResponse> toResponses(List<ProductResult> results);

    default PagedResponse<ProductResponse> toPagedResponse(PageResult<ProductResult> page) {
        return new PagedResponse<>(
                toResponses(page.content()),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages());
    }

    // --------------------------------------------------------------- support

    @Named("blankToNull")
    default String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Named("trim")
    default String trim(String value) {
        return value == null ? null : value.trim();
    }

    @Named("toSortDirection")
    default SortDirection toSortDirection(String value) {
        return SortDirection.fromString(value);
    }
}
