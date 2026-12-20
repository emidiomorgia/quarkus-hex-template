package com.example.catalog.application.port.out;

import java.math.BigDecimal;

/**
 * Filtri di ricerca passati alla port di persistenza. Tutti opzionali (null = nessun filtro).
 */
public record ProductSearchCriteria(
        String name,
        String category,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Boolean active) {
}
