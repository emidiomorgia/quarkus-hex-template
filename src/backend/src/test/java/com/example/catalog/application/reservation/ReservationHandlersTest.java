package com.example.catalog.application.reservation;

import com.example.catalog.application.cqs.Command;
import com.example.catalog.application.reservation.command.AdjustStockCommand;
import com.example.catalog.application.reservation.command.CancelReservationCommand;
import com.example.catalog.application.reservation.command.ChangeReservationCommand;
import com.example.catalog.application.reservation.command.PatchReservationCommand;
import com.example.catalog.application.reservation.command.PlaceReservationCommand;
import com.example.catalog.application.reservation.command.RegisterStockItemCommand;
import com.example.catalog.application.reservation.handler.ReservationCommandHandler;
import com.example.catalog.application.reservation.handler.ReservationDomainEventHandler;
import com.example.catalog.application.reservation.port.ReservationIntegrationEvent;
import com.example.catalog.application.reservation.port.ReservationIntegrationEvent.Type;
import com.example.catalog.application.service.MutableClock;
import com.example.catalog.domain.reservation.ReservationPolicy;
import com.example.catalog.domain.reservation.event.ReservationCancelled;
import com.example.catalog.domain.reservation.event.ReservationPlaced;
import com.example.catalog.domain.reservation.event.ReservationQuantityChanged;
import com.example.catalog.domain.reservation.exception.DuplicateStockItemException;
import com.example.catalog.domain.reservation.exception.InsufficientStockException;
import com.example.catalog.domain.reservation.exception.ReservationNotFoundException;
import com.example.catalog.domain.reservation.exception.StockItemNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Handler chiamati direttamente, senza bus ne' CDI. Bus e transazione sono coperti da CdiCommandBusTest. */
class ReservationHandlersTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    private final InMemoryReservationStore store = new InMemoryReservationStore();
    private final List<ReservationIntegrationEvent> published = new ArrayList<>();
    private final ReservationCommandHandler commands = new ReservationCommandHandler(
            store.reservationRepository, store.stockItemRepository,
            new ReservationPolicy(store.stockItemRepository, store.reservationRepository, new BigDecimal("0.5")),
            new MutableClock(NOW));
    private final ReservationDomainEventHandler events =
            new ReservationDomainEventHandler(store.stockItemRepository, published::add);

    @BeforeEach
    void setUp() {
        commands.on(new RegisterStockItemCommand("SKU-1", "Mouse", 100));
    }

    private UUID place(int quantity) {
        var command = new PlaceReservationCommand("SKU-1", "C1", quantity, "nota");
        commands.on(command);
        assertTrue(command.isHandled());
        return command.response();
    }

    /** Consegna i domain event in coda, come farebbe il bus. */
    private void deliverEvents() {
        for (var event : List.copyOf(store.events)) {
            switch (event) {
                case ReservationPlaced e -> events.on(e);
                case ReservationQuantityChanged e -> events.on(e);
                case ReservationCancelled e -> events.on(e);
                default -> throw new AssertionError(event);
            }
        }
        store.events.clear();
    }

    @Test
    void command_changes_only_the_first_aggregate_and_the_event_the_second() {
        UUID id = place(40);
        assertEquals(40, store.reservations.get(id).getQuantity());
        assertEquals(0, store.stockItems.get("SKU-1").getAllocated());

        deliverEvents();
        assertEquals(40, store.stockItems.get("SKU-1").getAllocated());
        assertEquals(List.of(new ReservationIntegrationEvent(Type.CONFIRMED, id, "SKU-1", "C1", 40, 60, NOW)), published);
    }

    @Test
    void change_and_cancel_realign_the_stock() {
        UUID id = place(40);
        deliverEvents();

        commands.on(new ChangeReservationCommand(id, 50, null));
        deliverEvents();
        assertEquals(50, store.stockItems.get("SKU-1").getAllocated());
        assertNull(store.reservations.get(id).getNote());

        commands.on(new PatchReservationCommand(id, 10, null));
        deliverEvents();
        assertEquals(10, store.stockItems.get("SKU-1").getAllocated());

        commands.on(new CancelReservationCommand(id));
        deliverEvents();
        assertEquals(0, store.stockItems.get("SKU-1").getAllocated());
        assertFalse(store.reservations.containsKey(id));
        assertEquals(List.of(Type.CONFIRMED, Type.CHANGED, Type.CHANGED, Type.CANCELLED),
                published.stream().map(ReservationIntegrationEvent::type).toList());
    }

    @Test
    void patch_keeps_the_missing_fields() {
        UUID id = place(5);
        store.events.clear();

        commands.on(new PatchReservationCommand(id, null, "nuova"));

        assertEquals(5, store.reservations.get(id).getQuantity());
        assertEquals("nuova", store.reservations.get(id).getNote());
        assertTrue(store.events.isEmpty());
    }

    @Test
    void insufficient_stock_publishes_nothing() {
        var event = new ReservationPlaced(UUID.randomUUID(), "SKU-1", "C1", 101, NOW);

        assertThrows(InsufficientStockException.class, () -> events.on(event));
        assertTrue(published.isEmpty());
    }

    @Test
    void missing_or_duplicate_aggregates_are_rejected_without_a_reply() {
        assertThrows(ReservationNotFoundException.class,
                () -> commands.on(new CancelReservationCommand(UUID.randomUUID())));
        assertThrows(StockItemNotFoundException.class, () -> commands.on(new AdjustStockCommand("NOPE", 1)));

        Command<Void> duplicate = new RegisterStockItemCommand("SKU-1", "Altro", 1);
        assertThrows(DuplicateStockItemException.class,
                () -> commands.on((RegisterStockItemCommand) duplicate));
        assertFalse(duplicate.isHandled());
    }

    @Test
    void adjust_changes_the_physical_stock() {
        commands.on(new AdjustStockCommand("SKU-1", 7));
        assertEquals(7, store.stockItems.get("SKU-1").getOnHand());
    }
}
