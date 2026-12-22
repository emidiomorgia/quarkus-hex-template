package com.example.catalog.domain.reservation;

import java.util.Optional;

/** Repository dell'aggregato {@link StockItem}. Fa parte del dominio perche' lo usa {@link ReservationPolicy}. */
public interface StockItemRepository {

    Optional<StockItem> findBySku(String sku);

    /** Inserisce o aggiorna l'aggregato e affida al bus i suoi domain event. */
    void save(StockItem stockItem);
}
