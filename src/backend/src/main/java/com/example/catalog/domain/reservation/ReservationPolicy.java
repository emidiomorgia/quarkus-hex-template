package com.example.catalog.domain.reservation;

import com.example.catalog.domain.reservation.exception.CustomerShareExceededException;
import com.example.catalog.domain.reservation.exception.StockItemNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Domain service: un cliente non puo' prenotare piu' di una quota della giacenza fisica di uno SKU.
 * <p>
 * La regola non sta in un aggregato perche' servono dati che nessuna istanza in memoria possiede:
 * la giacenza ({@link StockItem}) e la somma delle altre prenotazioni dello stesso cliente
 * (altre istanze di {@link StockReservation}).
 * <p>
 * L'ordine delle letture conta: prima lo StockItem, poi la somma. Se nel frattempo un'altra transazione
 * conferma una prenotazione, la versione dello StockItem letta qui e' superata e il salvataggio fallisce.
 */
public class ReservationPolicy {

    private final StockItemRepository stockItems;
    private final StockReservationRepository reservations;
    private final BigDecimal maxCustomerShare;

    public ReservationPolicy(StockItemRepository stockItems, StockReservationRepository reservations,
                             BigDecimal maxCustomerShare) {
        if (maxCustomerShare.signum() <= 0 || maxCustomerShare.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("maxCustomerShare must be in (0, 1]");
        }
        this.stockItems = stockItems;
        this.reservations = reservations;
        this.maxCustomerShare = maxCustomerShare;
    }

    /** @param quantity quantita' totale richiesta per la prenotazione (non l'incremento) */
    public void ensureCanReserve(UUID reservationId, String sku, String customerCode, int quantity) {
        StockItem stockItem = stockItems.findBySku(sku).orElseThrow(() -> new StockItemNotFoundException(sku));
        long alreadyReserved = reservations.sumReservedQuantity(sku, customerCode, reservationId);
        long limit = maxCustomerShare.multiply(BigDecimal.valueOf(stockItem.getOnHand()))
                .setScale(0, RoundingMode.FLOOR).longValueExact();

        if (alreadyReserved + quantity > limit) {
            throw new CustomerShareExceededException(customerCode, sku, alreadyReserved, quantity, limit);
        }
    }
}
