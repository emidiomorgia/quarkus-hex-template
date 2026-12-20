package com.example.catalog.application.command;

import java.util.List;

/**
 * Aggiornamento parziale (PATCH): un campo null significa "non modificare".
 * Per categories una lista vuota svuota le categorie, null le lascia invariate.
 */
public record PatchSupplierCommand(
        String id,
        String code,
        String name,
        String email,
        String country,
        List<String> categories,
        Boolean active) {
}
