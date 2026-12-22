package com.example.catalog.domain.reservation;

import java.util.Optional;
import java.util.UUID;

/** Repository dell'aggregato {@link StockReservation}. */
public interface StockReservationRepository {

    Optional<StockReservation> findById(UUID id);

    /**
     * Quantita' totale prenotata dal cliente sullo SKU, esclusa la prenotazione indicata.
     * Attraversa piu' istanze dell'aggregato: si puo' calcolare solo sullo store.
     */
    long sumReservedQuantity(String sku, String customerCode, UUID excludedReservationId);

    /** Inserisce o aggiorna l'aggregato e affida al bus i suoi domain event. */
    void save(StockReservation reservation);

    /** Rimuove l'aggregato e affida al bus i suoi domain event. */
    void delete(StockReservation reservation);
}
