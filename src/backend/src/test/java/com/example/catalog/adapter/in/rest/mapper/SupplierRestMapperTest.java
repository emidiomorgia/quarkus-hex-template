package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.CreateSupplierRequest;
import com.example.catalog.adapter.in.rest.request.PatchSupplierRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceSupplierRequest;
import com.example.catalog.adapter.in.rest.request.SearchSuppliersRequest;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.SupplierResponse;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SupplierRestMapperTest {

    private final SupplierRestMapper mapper = Mappers.getMapper(SupplierRestMapper.class);

    @Test
    void search_request_to_query_normalizes_filters_and_direction() {
        var request = new SearchSuppliersRequest();
        request.setName("  ");
        request.setCountry(" it ");
        request.setCategory(" Audio ");
        request.setPage(1);
        request.setSize(5);
        request.setSort("code");
        request.setDirection("DESC");

        var query = mapper.toQuery(request);

        assertNull(query.name());
        assertEquals("IT", query.country());
        assertEquals("audio", query.category());
        assertEquals(1, query.page());
        assertEquals(5, query.size());
        assertEquals("code", query.sortBy());
        assertEquals(SortDirection.DESC, query.direction());
    }

    @Test
    void create_request_to_command_normalizes_text_and_categories() {
        var request = new CreateSupplierRequest(" SUP-1 ", " Periferiche Srl ", " Ordini@Periferiche.IT ", "it",
                List.of(" Audio ", "audio", "Video"), true);

        var command = mapper.toCommand(request);

        assertEquals("SUP-1", command.code());
        assertEquals("Periferiche Srl", command.name());
        assertEquals("ordini@periferiche.it", command.email());
        assertEquals("IT", command.country());
        assertEquals(List.of("audio", "video"), command.categories());
    }

    @Test
    void create_and_replace_without_categories_mean_empty_list() {
        var create = new CreateSupplierRequest("S", "N", "a@b.it", "IT", null, true);
        var replace = new ReplaceSupplierRequest("S", "N", "a@b.it", "IT", null, true);

        assertEquals(List.of(), mapper.toCommand(create).categories());
        assertEquals(List.of(), mapper.toCommand("id-1", replace).categories());
        assertEquals("id-1", mapper.toCommand("id-1", replace).id());
    }

    @Test
    void patch_request_keeps_nulls() {
        var request = new PatchSupplierRequest(null, " Nuovo ", null, "fr", null, null);

        var command = mapper.toCommand("abc", request);

        assertEquals("abc", command.id());
        assertEquals("Nuovo", command.name());
        assertEquals("FR", command.country());
        assertNull(command.code());
        assertNull(command.email());
        assertNull(command.categories());
        assertNull(command.active());
    }

    @Test
    void page_result_to_paged_response() {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        var result = new SupplierResult("id-1", "S", "N", "a@b.it", "IT", List.of("audio"), true, now, now);
        var page = new PageResult<>(List.of(result), 21, 0, 10);

        PagedResponse<SupplierResponse> response = mapper.toPagedResponse(page);

        assertEquals(1, response.items().size());
        assertEquals(21, response.totalElements());
        assertEquals(3, response.totalPages());
        assertEquals("id-1", response.items().get(0).id());
        assertEquals(List.of("audio"), response.items().get(0).categories());
    }
}
