package com.example.catalog.application.reservation;

import com.example.catalog.domain.reservation.StockItem;
import com.example.catalog.domain.reservation.StockItemRepository;
import com.example.catalog.domain.reservation.StockReservation;
import com.example.catalog.domain.reservation.StockReservationRepository;
import com.example.catalog.domain.shared.DomainEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Fake in memoria dei due repository; registra i domain event raccolti al salvataggio. */
public class InMemoryReservationStore {

    public final Map<UUID, StockReservation> reservations = new HashMap<>();
    public final Map<String, StockItem> stockItems = new HashMap<>();
    public final List<DomainEvent> events = new ArrayList<>();

    public final StockItemRepository stockItemRepository = new StockItemRepository() {
        @Override
        public Optional<StockItem> findBySku(String sku) {
            return Optional.ofNullable(stockItems.get(sku)).map(InMemoryReservationStore::copy);
        }

        @Override
        public void save(StockItem item) {
            stockItems.put(item.getSku(), copy(item));
            events.addAll(item.pullDomainEvents());
        }
    };

    public final StockReservationRepository reservationRepository = new StockReservationRepository() {
        @Override
        public Optional<StockReservation> findById(UUID id) {
            return Optional.ofNullable(reservations.get(id)).map(InMemoryReservationStore::copy);
        }

        @Override
        public long sumReservedQuantity(String sku, String customerCode, UUID excluded) {
            return reservations.values().stream()
                    .filter(r -> r.getSku().equals(sku) && r.getCustomerCode().equals(customerCode))
                    .filter(r -> !r.getId().equals(excluded))
                    .mapToLong(StockReservation::getQuantity).sum();
        }

        @Override
        public void save(StockReservation reservation) {
            reservations.put(reservation.getId(), copy(reservation));
            events.addAll(reservation.pullDomainEvents());
        }

        @Override
        public void delete(StockReservation reservation) {
            reservations.remove(reservation.getId());
            events.addAll(reservation.pullDomainEvents());
        }
    };

    /** Copie: simulano il confine di persistenza. */
    private static StockItem copy(StockItem i) {
        return StockItem.rehydrate(i.getSku(), i.getProductName(), i.getOnHand(), i.getAllocated(),
                i.getCreatedAt(), i.getUpdatedAt());
    }

    private static StockReservation copy(StockReservation r) {
        return StockReservation.rehydrate(r.getId(), r.getSku(), r.getCustomerCode(), r.getQuantity(), r.getNote(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}
