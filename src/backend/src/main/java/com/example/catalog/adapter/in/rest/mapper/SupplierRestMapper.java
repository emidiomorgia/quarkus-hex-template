package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.CreateSupplierRequest;
import com.example.catalog.adapter.in.rest.request.PatchSupplierRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceSupplierRequest;
import com.example.catalog.adapter.in.rest.request.SearchSuppliersRequest;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.SupplierResponse;
import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.DeleteSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.query.GetSupplierByIdQuery;
import com.example.catalog.application.query.SearchSuppliersQuery;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Locale;

/**
 * Traduzione tra il contratto HTTP dei fornitori e il contratto dell'application layer.
 * Normalizzazione: testi trimmati, email e categorie minuscole, paese maiuscolo,
 * categorie senza duplicati.
 */
@Mapper
public interface SupplierRestMapper {

    // ------------------------------------------------------- request -> input

    @Mapping(target = "name", qualifiedByName = "blankToNull")
    @Mapping(target = "country", qualifiedByName = "upperOrNull")
    @Mapping(target = "category", qualifiedByName = "lowerOrNull")
    @Mapping(target = "sortBy", source = "sort")
    @Mapping(target = "direction", qualifiedByName = "toSortDirection")
    SearchSuppliersQuery toQuery(SearchSuppliersRequest request);

    default GetSupplierByIdQuery toQuery(String id) {
        return new GetSupplierByIdQuery(id);
    }

    @Mapping(target = "code", qualifiedByName = "trim")
    @Mapping(target = "name", qualifiedByName = "trim")
    @Mapping(target = "email", qualifiedByName = "lowerOrNull")
    @Mapping(target = "country", qualifiedByName = "upperOrNull")
    @Mapping(target = "categories", qualifiedByName = "categoriesOrEmpty")
    CreateSupplierCommand toCommand(CreateSupplierRequest request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "code", source = "request.code", qualifiedByName = "trim")
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "email", source = "request.email", qualifiedByName = "lowerOrNull")
    @Mapping(target = "country", source = "request.country", qualifiedByName = "upperOrNull")
    @Mapping(target = "categories", source = "request.categories", qualifiedByName = "categoriesOrEmpty")
    ReplaceSupplierCommand toCommand(String id, ReplaceSupplierRequest request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "code", source = "request.code", qualifiedByName = "trim")
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "email", source = "request.email", qualifiedByName = "lowerOrNull")
    @Mapping(target = "country", source = "request.country", qualifiedByName = "upperOrNull")
    @Mapping(target = "categories", source = "request.categories", qualifiedByName = "categoriesOrNull")
    PatchSupplierCommand toCommand(String id, PatchSupplierRequest request);

    default DeleteSupplierCommand toDeleteCommand(String id) {
        return new DeleteSupplierCommand(id);
    }

    // ------------------------------------------------------ result -> output

    SupplierResponse toResponse(SupplierResult result);

    List<SupplierResponse> toResponses(List<SupplierResult> results);

    default PagedResponse<SupplierResponse> toPagedResponse(PageResult<SupplierResult> page) {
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

    @Named("upperOrNull")
    default String upperOrNull(String value) {
        String v = blankToNull(value);
        return v == null ? null : v.toUpperCase(Locale.ROOT);
    }

    @Named("lowerOrNull")
    default String lowerOrNull(String value) {
        String v = blankToNull(value);
        return v == null ? null : v.toLowerCase(Locale.ROOT);
    }

    /** POST/PUT: categorie assenti = nessuna categoria. */
    @Named("categoriesOrEmpty")
    default List<String> categoriesOrEmpty(List<String> values) {
        return values == null ? List.of() : normalizeCategories(values);
    }

    /** PATCH: categorie assenti = non modificare. */
    @Named("categoriesOrNull")
    default List<String> categoriesOrNull(List<String> values) {
        return values == null ? null : normalizeCategories(values);
    }

    private List<String> normalizeCategories(List<String> values) {
        return values.stream()
                .map(v -> v.trim().toLowerCase(Locale.ROOT))
                .distinct()
                .toList();
    }

    @Named("toSortDirection")
    default SortDirection toSortDirection(String value) {
        return SortDirection.fromString(value);
    }
}
