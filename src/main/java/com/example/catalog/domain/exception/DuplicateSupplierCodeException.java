package com.example.catalog.domain.exception;

import lombok.Getter;

public class DuplicateSupplierCodeException extends RuntimeException {

    @Getter
    private final String code;

    public DuplicateSupplierCodeException(String code) {
        super("A supplier with code '" + code + "' already exists");
        this.code = code;
    }
}
