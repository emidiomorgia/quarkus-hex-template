package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.CreateProductRequest;
import com.example.catalog.adapter.in.rest.request.PatchProductRequest;
import com.example.catalog.adapter.in.rest.request.SearchProductsRequest;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.ProductResponse;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductRestMapperTest {

    private final ProductRestMapper mapper = Mappers.getMapper(ProductRestMapper.class);

    @Test
    void search_request_to_query_normalizes_blank_filters_and_direction() {
        var request = new SearchProductsRequest();
        request.setName("  ");
        request.setCategory(" peripherals ");
        request.setPage(2);
        request.setSize(10);
        request.setSort("price");
        request.setDirection("DESC");

        var query = mapper.toQuery(request);

        assertNull(query.name());
        assertEquals("peripherals", query.category());
        assertEquals(2, query.page());
        assertEquals(10, query.size());
        assertEquals("price", query.sortBy());
        assertEquals(SortDirection.DESC, query.direction());
    }

    @Test
    void create_request_to_command_trims_text() {
        var request = new CreateProductRequest(" SKU-1 ", " Mouse ", "d", " peripherals ",
                new BigDecimal("9.99"), 4, true);

        var command = mapper.toCommand(request);

        assertEquals("SKU-1", command.sku());
        assertEquals("Mouse", command.name());
        assertEquals("peripherals", command.category());
        assertEquals(4, command.stock());
    }

    @Test
    void patch_request_keeps_nulls() {
        var request = new PatchProductRequest(null, " Nuovo ", null, null, null, null, null);

        var command = mapper.toCommand(5L, request);

        assertEquals(5L, command.id());
        assertEquals("Nuovo", command.name());
        assertNull(command.sku());
        assertNull(command.price());
        assertNull(command.active());
    }

    @Test
    void page_result_to_paged_response() {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        var result = new ProductResult(1L, "S", "N", null, "c", BigDecimal.TEN, 1, true, now, now);
        var page = new PageResult<>(List.of(result), 21, 0, 10);

        PagedResponse<ProductResponse> response = mapper.toPagedResponse(page);

        assertEquals(1, response.items().size());
        assertEquals(21, response.totalElements());
        assertEquals(3, response.totalPages());
        assertEquals("S", response.items().get(0).sku());
    }
}
