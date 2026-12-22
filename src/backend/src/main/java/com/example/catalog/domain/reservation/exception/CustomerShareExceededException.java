package com.example.catalog.domain.reservation.exception;

import com.example.catalog.domain.shared.DomainRuleViolationException;

public class CustomerShareExceededException extends DomainRuleViolationException {

    public CustomerShareExceededException(String customerCode, String sku, long alreadyReserved, int requested,
                                          long limit) {
        super("CUSTOMER_SHARE_EXCEEDED",
                "Customer '" + customerCode + "' can reserve at most " + limit + " units of '" + sku + "': "
                        + alreadyReserved + " already reserved, " + requested + " requested");
    }
}
