package com.example.catalog.domain.exception;

import lombok.Getter;

public class DuplicateSkuException extends RuntimeException {

    @Getter
    private final String sku;

    public DuplicateSkuException(String sku) {
        super("A product with SKU '" + sku + "' already exists");
        this.sku = sku;
    }
}
