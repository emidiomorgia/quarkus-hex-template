package com.example.catalog.application.reservation.query;

import com.example.catalog.application.cqs.Query;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.reservation.view.ReservationView;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Ricerca paginata; i filtri null non si applicano. */
@Getter
@RequiredArgsConstructor
public class SearchReservationsQuery extends Query<PageResult<ReservationView>> {

    private final String sku;
    private final String customerCode;
    private final PageRequest page;
}
