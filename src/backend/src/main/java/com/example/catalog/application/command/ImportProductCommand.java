package com.example.catalog.application.command;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Richiesta di import di un prodotto arrivata da un altro microservizio.
 * <p>
 * {@code sourceEventId} e' l'id dell'integration event di origine: serve solo per log e tracciamento,
 * non e' un campo di {@link com.example.catalog.domain.model.Product}.
 */
public record ImportProductCommand(
        UUID sourceEventId,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        int stock,
        boolean active) {
}
