package com.example.catalog.domain.reservation;

import com.example.catalog.domain.reservation.event.ReservationCancelled;
import com.example.catalog.domain.reservation.event.ReservationPlaced;
import com.example.catalog.domain.reservation.event.ReservationQuantityChanged;
import com.example.catalog.domain.shared.AggregateRoot;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Aggregato: prenotazione di una quantita' di uno SKU da parte di un cliente.
 * <p>
 * Nessun setter: lo stato cambia solo con operazioni di dominio, che verificano le regole e registrano
 * i domain event. SKU e cliente non cambiano dopo la creazione. Non conosce {@link StockItem}:
 * la giacenza si aggiorna in reazione agli eventi.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class StockReservation extends AggregateRoot {

    private final UUID id;
    private final String sku;
    private final String customerCode;
    private int quantity;
    private String note;
    private final Instant createdAt;
    private Instant updatedAt;

    /** Nuova prenotazione. L'id nasce nel dominio, quindi e' disponibile negli eventi prima del salvataggio. */
    public static StockReservation place(UUID id, String sku, String customerCode, int quantity, String note,
                                         ReservationPolicy policy, Instant now) {
        requirePositive(quantity);
        policy.ensureCanReserve(id, sku, customerCode, quantity);

        var reservation = new StockReservation(id, sku, customerCode, quantity, note, now, now);
        reservation.registerEvent(new ReservationPlaced(id, sku, customerCode, quantity, now));
        return reservation;
    }

    /** Ricostruisce l'aggregato dallo store: nessuna regola e nessun evento. */
    public static StockReservation rehydrate(UUID id, String sku, String customerCode, int quantity, String note,
                                             Instant createdAt, Instant updatedAt) {
        return new StockReservation(id, sku, customerCode, quantity, note, createdAt, updatedAt);
    }

    public void change(int newQuantity, String newNote, ReservationPolicy policy, Instant now) {
        requirePositive(newQuantity);
        // Una riduzione e' sempre ammessa, anche se nel frattempo la giacenza (e quindi il limite) e' calata
        if (newQuantity > quantity) {
            policy.ensureCanReserve(id, sku, customerCode, newQuantity);
        }
        if (newQuantity != quantity) {
            registerEvent(new ReservationQuantityChanged(id, sku, customerCode, quantity, newQuantity, now));
        }
        quantity = newQuantity;
        note = newNote;
        updatedAt = now;
    }

    public void cancel(Instant now) {
        registerEvent(new ReservationCancelled(id, sku, customerCode, quantity, now));
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be > 0");
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof StockReservation other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
