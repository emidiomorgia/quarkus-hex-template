package com.example.catalog.domain.reservation.exception;

import com.example.catalog.domain.shared.DomainRuleViolationException;

public class StockBelowAllocatedException extends DomainRuleViolationException {

    public StockBelowAllocatedException(String sku, int onHand, int allocated) {
        super("STOCK_BELOW_ALLOCATED", "Stock of '" + sku + "' cannot be set to " + onHand + ": "
                + allocated + " units are already allocated to reservations");
    }
}
