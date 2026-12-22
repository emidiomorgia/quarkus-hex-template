package com.example.catalog.application.reservation.query;

import com.example.catalog.application.cqs.Query;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.reservation.view.StockItemView;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Elenco paginato delle giacenze, in ordine di SKU. */
@Getter
@RequiredArgsConstructor
public class SearchStockItemsQuery extends Query<PageResult<StockItemView>> {

    private final String sku;
    private final PageRequest page;
}
