package com.example.catalog.domain.reservation.exception;

import com.example.catalog.domain.shared.DomainException;

public class StockItemNotFoundException extends DomainException {

    public StockItemNotFoundException(String sku) {
        super("STOCK_ITEM_NOT_FOUND", "Stock item '" + sku + "' not found");
    }
}
