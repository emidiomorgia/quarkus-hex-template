package com.example.catalog.domain.exception;

import lombok.Getter;

public class SupplierNotFoundException extends RuntimeException {

    @Getter
    private final String supplierId;

    public SupplierNotFoundException(String supplierId) {
        super("Supplier " + supplierId + " not found");
        this.supplierId = supplierId;
    }
}
