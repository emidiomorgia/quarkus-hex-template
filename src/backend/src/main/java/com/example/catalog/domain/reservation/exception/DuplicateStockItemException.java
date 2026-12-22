package com.example.catalog.domain.reservation.exception;

import com.example.catalog.domain.shared.DomainException;

public class DuplicateStockItemException extends DomainException {

    public DuplicateStockItemException(String sku) {
        super("DUPLICATE_STOCK_ITEM", "A stock item with SKU '" + sku + "' already exists");
    }
}
