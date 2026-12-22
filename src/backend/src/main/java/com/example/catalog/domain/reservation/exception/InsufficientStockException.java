package com.example.catalog.domain.reservation.exception;

import com.example.catalog.domain.shared.DomainRuleViolationException;

public class InsufficientStockException extends DomainRuleViolationException {

    public InsufficientStockException(String sku, int requested, int available) {
        super("INSUFFICIENT_STOCK",
                "Only " + available + " units of '" + sku + "' are available, " + requested + " requested");
    }
}
