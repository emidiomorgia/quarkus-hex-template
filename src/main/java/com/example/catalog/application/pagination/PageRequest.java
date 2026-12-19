package com.example.catalog.application.pagination;

/**
 * Richiesta di paginazione indipendente dal framework di persistenza.
 *
 * @param page      indice pagina, 0-based
 * @param size      dimensione pagina
 * @param sortBy    campo logico di ordinamento (name, price, sku, createdAt)
 * @param direction direzione di ordinamento
 */
public record PageRequest(int page, int size, String sortBy, SortDirection direction) {

    public PageRequest {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (size < 1) throw new IllegalArgumentException("size must be >= 1");
        if (direction == null) direction = SortDirection.ASC;
    }
}
