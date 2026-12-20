package com.example.catalog.domain.exception;

import lombok.Getter;

public class ProductNotFoundException extends RuntimeException {

    @Getter
    private final Long productId;

    public ProductNotFoundException(Long productId) {
        super("Product " + productId + " not found");
        this.productId = productId;
    }
}
