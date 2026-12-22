package com.example.catalog.application.reservation.handler;

import com.example.catalog.application.reservation.port.ReservationReadRepository;
import com.example.catalog.application.reservation.query.GetReservationQuery;
import com.example.catalog.application.reservation.query.GetStockItemQuery;
import com.example.catalog.application.reservation.query.SearchReservationsQuery;
import com.example.catalog.application.reservation.query.SearchStockItemsQuery;
import com.example.catalog.domain.reservation.exception.ReservationNotFoundException;
import com.example.catalog.domain.reservation.exception.StockItemNotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.ObservesAsync;
import lombok.RequiredArgsConstructor;

/** Application service, lato query: legge le view, non carica aggregati e non scrive. */
@ApplicationScoped
@RequiredArgsConstructor
public class ReservationQueryHandler {

    private final ReservationReadRepository readRepository;

    public void on(@ObservesAsync GetReservationQuery query) {
        query.reply(readRepository.findReservation(query.getId())
                .orElseThrow(() -> new ReservationNotFoundException(query.getId())));
    }

    public void on(@ObservesAsync SearchReservationsQuery query) {
        query.reply(readRepository.searchReservations(query.getSku(), query.getCustomerCode(), query.getPage()));
    }

    public void on(@ObservesAsync GetStockItemQuery query) {
        query.reply(readRepository.findStockItem(query.getSku())
                .orElseThrow(() -> new StockItemNotFoundException(query.getSku())));
    }

    public void on(@ObservesAsync SearchStockItemsQuery query) {
        query.reply(readRepository.searchStockItems(query.getSku(), query.getPage()));
    }
}
