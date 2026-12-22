package com.example.catalog.application.reservation.query;

import com.example.catalog.application.cqs.Query;
import com.example.catalog.application.reservation.view.StockItemView;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Dettaglio di una giacenza. */
@Getter
@RequiredArgsConstructor
public class GetStockItemQuery extends Query<StockItemView> {

    private final String sku;
}
