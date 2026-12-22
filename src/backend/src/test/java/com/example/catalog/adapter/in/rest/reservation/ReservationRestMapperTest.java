package com.example.catalog.adapter.in.rest.reservation;

import com.example.catalog.adapter.in.rest.reservation.request.PlaceReservationRequest;
import com.example.catalog.adapter.in.rest.reservation.request.SearchReservationsRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.reservation.view.StockItemView;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReservationRestMapperTest {

    private final ReservationRestMapper mapper = Mappers.getMapper(ReservationRestMapper.class);

    @Test
    void blank_note_and_filters_become_null() {
        assertNull(mapper.toCommand(new PlaceReservationRequest("SKU-1", "C1", 1, "  ")).getNote());

        var request = new SearchReservationsRequest();
        request.setSku(" SKU ");
        request.setCustomerCode("");
        request.setSize(5);
        request.setSort("quantity");
        request.setDirection("DESC");
        var query = mapper.toQuery(request);
        assertEquals("SKU", query.getSku());
        assertNull(query.getCustomerCode());
        assertEquals("quantity", query.getPage().sortBy());
        assertEquals(SortDirection.DESC, query.getPage().direction());
    }

    @Test
    void stock_item_response_includes_the_available_quantity() {
        var view = new StockItemView("SKU-1", "Mouse", 10, 4, Instant.EPOCH, Instant.EPOCH);

        var page = mapper.toStockItemPage(new PageResult<>(List.of(view), 11, 1, 10));

        assertEquals(6, page.items().getFirst().available());
        assertEquals(2, page.totalPages());
    }
}
