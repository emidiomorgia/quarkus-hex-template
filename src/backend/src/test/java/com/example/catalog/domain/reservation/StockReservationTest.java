package com.example.catalog.domain.reservation;

import com.example.catalog.application.reservation.InMemoryReservationStore;
import com.example.catalog.domain.reservation.event.ReservationCancelled;
import com.example.catalog.domain.reservation.event.ReservationPlaced;
import com.example.catalog.domain.reservation.event.ReservationQuantityChanged;
import com.example.catalog.domain.reservation.exception.CustomerShareExceededException;
import com.example.catalog.domain.reservation.exception.StockItemNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Aggregato StockReservation e domain service ReservationPolicy (quota 50%). */
class StockReservationTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final String SKU = "SKU-1";

    private final InMemoryReservationStore store = new InMemoryReservationStore();
    private final ReservationPolicy policy = policy("0.5");

    private ReservationPolicy policy(String share) {
        return new ReservationPolicy(store.stockItemRepository, store.reservationRepository, new BigDecimal(share));
    }

    @BeforeEach
    void setUp() {
        store.stockItemRepository.save(StockItem.register(SKU, "Mouse", 101, NOW));
    }

    private StockReservation place(String customer, int quantity) {
        var reservation = StockReservation.place(UUID.randomUUID(), SKU, customer, quantity, null, policy, NOW);
        store.reservationRepository.save(reservation);
        return reservation;
    }

    @Test
    void place_registers_the_event_once() {
        var id = UUID.randomUUID();
        var reservation = StockReservation.place(id, SKU, "C1", 5, "nota", policy, NOW);

        assertEquals(List.of(new ReservationPlaced(id, SKU, "C1", 5, NOW)), reservation.pullDomainEvents());
        assertTrue(reservation.pullDomainEvents().isEmpty());
    }

    @Test
    void customer_share_counts_the_other_reservations_of_the_same_customer() {
        place("C1", 30);

        assertDoesNotThrow(() -> place("C1", 20)); // 50 = floor(101 * 0.5)
        assertThrows(CustomerShareExceededException.class, () -> place("C1", 1));
        assertDoesNotThrow(() -> place("C2", 50));
    }

    @Test
    void unknown_sku_is_rejected() {
        assertThrows(StockItemNotFoundException.class, () ->
                StockReservation.place(UUID.randomUUID(), "NOPE", "C1", 1, null, policy, NOW));
    }

    @Test
    void increase_is_checked_without_counting_itself_twice() {
        var reservation = place("C1", 30);

        reservation.change(50, null, policy, NOW);
        assertEquals(List.of(new ReservationQuantityChanged(reservation.getId(), SKU, "C1", 30, 50, NOW)),
                reservation.pullDomainEvents());
        assertThrows(CustomerShareExceededException.class, () -> reservation.change(51, null, policy, NOW));
        assertEquals(50, reservation.getQuantity());
    }

    @Test
    void reduction_is_allowed_even_over_the_limit() {
        var reservation = place("C1", 50);
        store.stockItemRepository.save(StockItem.rehydrate(SKU, "Mouse", 50, 50, NOW, NOW)); // limite ora 25

        assertDoesNotThrow(() -> reservation.change(40, null, policy, NOW));
    }

    @Test
    void changing_only_the_note_raises_no_event() {
        var reservation = place("C1", 5);
        reservation.change(5, "nuova", policy, NOW);

        assertEquals("nuova", reservation.getNote());
        assertTrue(reservation.pullDomainEvents().isEmpty());
    }

    @Test
    void cancel_registers_the_quantity_to_release() {
        var reservation = place("C1", 5);
        reservation.cancel(NOW);

        assertEquals(List.of(new ReservationCancelled(reservation.getId(), SKU, "C1", 5, NOW)),
                reservation.pullDomainEvents());
    }

    @Test
    void share_must_be_between_zero_and_one() {
        assertThrows(IllegalArgumentException.class, () -> policy("0"));
        assertThrows(IllegalArgumentException.class, () -> policy("1.1"));
    }
}
