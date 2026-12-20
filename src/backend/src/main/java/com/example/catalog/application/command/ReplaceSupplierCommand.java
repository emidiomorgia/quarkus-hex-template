package com.example.catalog.application.command;

import java.util.List;

/** Sostituzione completa (PUT): tutti i campi sono obbligatori. */
public record ReplaceSupplierCommand(
        String id,
        String code,
        String name,
        String email,
        String country,
        List<String> categories,
        boolean active) {
}
