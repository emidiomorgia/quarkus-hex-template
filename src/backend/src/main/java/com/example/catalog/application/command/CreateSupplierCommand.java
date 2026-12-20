package com.example.catalog.application.command;

import java.util.List;

public record CreateSupplierCommand(
        String code,
        String name,
        String email,
        String country,
        List<String> categories,
        boolean active) {
}
