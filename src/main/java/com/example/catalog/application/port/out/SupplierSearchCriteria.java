package com.example.catalog.application.port.out;

/**
 * Filtri di ricerca passati alla port di persistenza. Tutti opzionali (null = nessun filtro).
 *
 * @param name     contenuto nel nome, case-insensitive
 * @param country  codice paese ISO (maiuscolo)
 * @param category categoria fornita (minuscola)
 * @param active   stato attivo
 */
public record SupplierSearchCriteria(
        String name,
        String country,
        String category,
        Boolean active) {
}
