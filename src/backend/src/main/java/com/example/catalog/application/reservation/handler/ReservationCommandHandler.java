package com.example.catalog.application.reservation.handler;

import com.example.catalog.application.reservation.command.AdjustStockCommand;
import com.example.catalog.application.reservation.command.CancelReservationCommand;
import com.example.catalog.application.reservation.command.ChangeReservationCommand;
import com.example.catalog.application.reservation.command.PatchReservationCommand;
import com.example.catalog.application.reservation.command.PlaceReservationCommand;
import com.example.catalog.application.reservation.command.RegisterStockItemCommand;
import com.example.catalog.domain.reservation.ReservationPolicy;
import com.example.catalog.domain.reservation.StockItem;
import com.example.catalog.domain.reservation.StockItemRepository;
import com.example.catalog.domain.reservation.StockReservation;
import com.example.catalog.domain.reservation.StockReservationRepository;
import com.example.catalog.domain.reservation.exception.DuplicateStockItemException;
import com.example.catalog.domain.reservation.exception.ReservationNotFoundException;
import com.example.catalog.domain.reservation.exception.StockItemNotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.ObservesAsync;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.util.UUID;

/**
 * Application service, lato command: un metodo per command, invocato dal command bus su un thread diverso dal
 * chiamante ma nella transazione aperta dal bus.
 * <p>
 * Ogni command sulle prenotazioni modifica solo {@link StockReservation}. La giacenza cambia in reazione al
 * domain event, in {@link ReservationDomainEventHandler}.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReservationCommandHandler {

    private final StockReservationRepository reservations;
    private final StockItemRepository stockItems;
    private final ReservationPolicy policy;
    private final Clock clock;

    // --------------------------------------------------------- StockReservation

    public void on(@ObservesAsync PlaceReservationCommand command) {
        var reservation = StockReservation.place(UUID.randomUUID(), command.getSku(), command.getCustomerCode(),
                command.getQuantity(), command.getNote(), policy, clock.instant());
        reservations.save(reservation);
        command.reply(reservation.getId());
    }

    public void on(@ObservesAsync ChangeReservationCommand command) {
        var reservation = load(command.getId());
        reservation.change(command.getQuantity(), command.getNote(), policy, clock.instant());
        reservations.save(reservation);
        command.reply(null);
    }

    public void on(@ObservesAsync PatchReservationCommand command) {
        var reservation = load(command.getId());
        int quantity = command.getQuantity() == null ? reservation.getQuantity() : command.getQuantity();
        String note = command.getNote() == null ? reservation.getNote() : command.getNote();
        reservation.change(quantity, note, policy, clock.instant());
        reservations.save(reservation);
        command.reply(null);
    }

    public void on(@ObservesAsync CancelReservationCommand command) {
        var reservation = load(command.getId());
        reservation.cancel(clock.instant());
        reservations.delete(reservation);
        command.reply(null);
    }

    // ---------------------------------------------------------------- StockItem

    public void on(@ObservesAsync RegisterStockItemCommand command) {
        if (stockItems.findBySku(command.getSku()).isPresent()) {
            throw new DuplicateStockItemException(command.getSku());
        }
        stockItems.save(StockItem.register(
                command.getSku(), command.getProductName(), command.getOnHand(), clock.instant()));
        command.reply(null);
    }

    public void on(@ObservesAsync AdjustStockCommand command) {
        var stockItem = stockItems.findBySku(command.getSku())
                .orElseThrow(() -> new StockItemNotFoundException(command.getSku()));
        stockItem.adjustOnHand(command.getOnHand(), clock.instant());
        stockItems.save(stockItem);
        command.reply(null);
    }

    private StockReservation load(UUID id) {
        return reservations.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
    }
}
