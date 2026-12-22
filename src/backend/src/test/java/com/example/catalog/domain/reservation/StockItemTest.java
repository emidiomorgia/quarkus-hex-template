package com.example.catalog.domain.reservation;

import com.example.catalog.domain.reservation.exception.InsufficientStockException;
import com.example.catalog.domain.reservation.exception.StockBelowAllocatedException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StockItemTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T10:00:00Z");

    private final StockItem item = StockItem.register("SKU-1", "Mouse", 10, T0);

    @Test
    void allocate_and_release_move_the_available_quantity() {
        item.allocate(10, T1);
        assertEquals(0, item.available());
        assertEquals(T1, item.getUpdatedAt());

        item.release(4, T1);
        assertEquals(6, item.getAllocated());
        assertEquals(4, item.available());
    }

    @Test
    void cannot_allocate_more_than_available() {
        item.allocate(8, T1);

        assertThrows(InsufficientStockException.class, () -> item.allocate(3, T1));
        assertEquals(8, item.getAllocated());
    }

    @Test
    void cannot_release_more_than_allocated() {
        item.allocate(2, T1);
        assertThrows(IllegalStateException.class, () -> item.release(3, T1));
    }

    @Test
    void on_hand_cannot_go_below_allocated() {
        item.allocate(5, T1);

        assertThrows(StockBelowAllocatedException.class, () -> item.adjustOnHand(4, T1));
        item.adjustOnHand(5, T1);
        assertEquals(0, item.available());
    }

    @Test
    void rejects_non_positive_quantities() {
        assertThrows(IllegalArgumentException.class, () -> item.allocate(0, T1));
        assertThrows(IllegalArgumentException.class, () -> item.release(-1, T1));
        assertThrows(IllegalArgumentException.class, () -> item.adjustOnHand(-1, T1));
    }
}
