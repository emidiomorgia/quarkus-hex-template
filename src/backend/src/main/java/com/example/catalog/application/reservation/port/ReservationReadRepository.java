package com.example.catalog.application.reservation.port;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.reservation.view.ReservationView;
import com.example.catalog.application.reservation.view.StockItemView;

import java.util.Optional;
import java.util.UUID;

/** Port di uscita in sola lettura per le query: restituisce view gia' pronte, senza ricostruire gli aggregati. */
public interface ReservationReadRepository {

    Optional<ReservationView> findReservation(UUID id);

    PageResult<ReservationView> searchReservations(String sku, String customerCode, PageRequest page);

    Optional<StockItemView> findStockItem(String sku);

    PageResult<StockItemView> searchStockItems(String sku, PageRequest page);
}
