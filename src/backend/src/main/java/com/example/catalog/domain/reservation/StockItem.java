package com.example.catalog.domain.reservation;

import com.example.catalog.domain.reservation.exception.InsufficientStockException;
import com.example.catalog.domain.reservation.exception.StockBelowAllocatedException;
import com.example.catalog.domain.shared.AggregateRoot;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

/**
 * Aggregato: giacenza di uno SKU. Invariante: {@code 0 <= allocated <= onHand}.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class StockItem extends AggregateRoot {

    private final String sku;
    private final String productName;
    private int onHand;
    private int allocated;
    private final Instant createdAt;
    private Instant updatedAt;

    public static StockItem register(String sku, String productName, int onHand, Instant now) {
        if (onHand < 0) throw new IllegalArgumentException("onHand must be >= 0");
        return new StockItem(sku, productName, onHand, 0, now, now);
    }

    /** Ricostruisce l'aggregato dallo store: nessuna regola e nessun evento. */
    public static StockItem rehydrate(String sku, String productName, int onHand, int allocated,
                                      Instant createdAt, Instant updatedAt) {
        return new StockItem(sku, productName, onHand, allocated, createdAt, updatedAt);
    }

    public int available() {
        return onHand - allocated;
    }

    /** Impegna merce per una prenotazione. */
    public void allocate(int quantity, Instant now) {
        requirePositive(quantity);
        if (quantity > available()) {
            throw new InsufficientStockException(sku, quantity, available());
        }
        allocated += quantity;
        updatedAt = now;
    }

    /** Libera merce impegnata in precedenza. */
    public void release(int quantity, Instant now) {
        requirePositive(quantity);
        if (quantity > allocated) {
            throw new IllegalStateException("Cannot release " + quantity + " units of '" + sku + "': only "
                    + allocated + " allocated");
        }
        allocated -= quantity;
        updatedAt = now;
    }

    /** Rettifica della giacenza fisica (inventario, carico, scarico). */
    public void adjustOnHand(int newOnHand, Instant now) {
        if (newOnHand < 0) throw new IllegalArgumentException("onHand must be >= 0");
        if (newOnHand < allocated) {
            throw new StockBelowAllocatedException(sku, newOnHand, allocated);
        }
        onHand = newOnHand;
        updatedAt = now;
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be > 0");
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof StockItem other && sku.equals(other.sku);
    }

    @Override
    public int hashCode() {
        return sku.hashCode();
    }
}
