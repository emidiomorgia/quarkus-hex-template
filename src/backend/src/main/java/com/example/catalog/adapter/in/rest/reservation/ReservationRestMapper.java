package com.example.catalog.adapter.in.rest.reservation;

import com.example.catalog.adapter.in.rest.reservation.request.ChangeReservationRequest;
import com.example.catalog.adapter.in.rest.reservation.request.PatchReservationRequest;
import com.example.catalog.adapter.in.rest.reservation.request.PlaceReservationRequest;
import com.example.catalog.adapter.in.rest.reservation.request.RegisterStockItemRequest;
import com.example.catalog.adapter.in.rest.reservation.request.SearchReservationsRequest;
import com.example.catalog.adapter.in.rest.reservation.request.SearchStockItemsRequest;
import com.example.catalog.adapter.in.rest.reservation.response.ReservationResponse;
import com.example.catalog.adapter.in.rest.reservation.response.StockItemResponse;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.reservation.command.ChangeReservationCommand;
import com.example.catalog.application.reservation.command.PatchReservationCommand;
import com.example.catalog.application.reservation.command.PlaceReservationCommand;
import com.example.catalog.application.reservation.command.RegisterStockItemCommand;
import com.example.catalog.application.reservation.query.SearchReservationsQuery;
import com.example.catalog.application.reservation.query.SearchStockItemsQuery;
import com.example.catalog.application.reservation.view.ReservationView;
import com.example.catalog.application.reservation.view.StockItemView;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.UUID;
import java.util.function.Function;

/** Contratto HTTP &lt;-&gt; command, query e view. */
@Mapper
public interface ReservationRestMapper {

    default PlaceReservationCommand toCommand(PlaceReservationRequest r) {
        return new PlaceReservationCommand(r.sku(), r.customerCode(), r.quantity(), blankToNull(r.note()));
    }

    default ChangeReservationCommand toCommand(UUID id, ChangeReservationRequest r) {
        return new ChangeReservationCommand(id, r.quantity(), blankToNull(r.note()));
    }

    default PatchReservationCommand toCommand(UUID id, PatchReservationRequest r) {
        return new PatchReservationCommand(id, r.quantity(), blankToNull(r.note()));
    }

    default RegisterStockItemCommand toCommand(RegisterStockItemRequest r) {
        return new RegisterStockItemCommand(r.sku(), r.productName().trim(), r.onHand());
    }

    default SearchReservationsQuery toQuery(SearchReservationsRequest r) {
        return new SearchReservationsQuery(blankToNull(r.getSku()), blankToNull(r.getCustomerCode()),
                new PageRequest(r.getPage(), r.getSize(), r.getSort(), SortDirection.fromString(r.getDirection())));
    }

    default SearchStockItemsQuery toQuery(SearchStockItemsRequest r) {
        return new SearchStockItemsQuery(blankToNull(r.getSku()),
                new PageRequest(r.getPage(), r.getSize(), "sku", SortDirection.ASC));
    }

    ReservationResponse toResponse(ReservationView view);

    @Mapping(target = "available", expression = "java(view.available())")
    StockItemResponse toResponse(StockItemView view);

    default PagedResponse<ReservationResponse> toReservationPage(PageResult<ReservationView> page) {
        return toPage(page, this::toResponse);
    }

    default PagedResponse<StockItemResponse> toStockItemPage(PageResult<StockItemView> page) {
        return toPage(page, this::toResponse);
    }

    private static <V, R> PagedResponse<R> toPage(PageResult<V> page, Function<V, R> mapper) {
        return new PagedResponse<>(page.content().stream().map(mapper).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
