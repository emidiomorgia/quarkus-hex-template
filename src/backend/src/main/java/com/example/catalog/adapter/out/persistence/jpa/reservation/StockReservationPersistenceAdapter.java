package com.example.catalog.adapter.out.persistence.jpa.reservation;

import com.example.catalog.adapter.out.persistence.jpa.reservation.entity.StockReservationEntity;
import com.example.catalog.adapter.out.persistence.jpa.reservation.mapper.ReservationEntityMapper;
import com.example.catalog.adapter.out.persistence.jpa.reservation.repository.StockReservationPanacheRepository;
import com.example.catalog.application.cqs.DomainEventCollector;
import com.example.catalog.domain.reservation.StockReservation;
import com.example.catalog.domain.reservation.StockReservationRepository;
import com.example.catalog.domain.shared.ConcurrentUpdateException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.UUID;

/** Il salvataggio dell'aggregato consegna i suoi domain event al {@link DomainEventCollector}. */
@ApplicationScoped
@RequiredArgsConstructor
public class StockReservationPersistenceAdapter implements StockReservationRepository {

    private final StockReservationPanacheRepository panacheRepository;
    private final ReservationEntityMapper mapper;
    private final DomainEventCollector domainEvents;

    @Override
    public Optional<StockReservation> findById(UUID id) {
        return panacheRepository.findByIdOptional(id).map(mapper::toDomain);
    }

    @Override
    public long sumReservedQuantity(String sku, String customerCode, UUID excludedReservationId) {
        return panacheRepository.sumQuantity(sku, customerCode, excludedReservationId);
    }

    @Override
    public void save(StockReservation reservation) {
        var existing = panacheRepository.findByIdOptional(reservation.getId());
        var entity = existing.orElseGet(StockReservationEntity::new);
        mapper.copyToEntity(reservation, entity);
        if (existing.isEmpty()) {
            panacheRepository.persist(entity);
        }
        flush(reservation);
        domainEvents.collectFrom(reservation);
    }

    @Override
    public void delete(StockReservation reservation) {
        panacheRepository.findByIdOptional(reservation.getId()).ifPresent(panacheRepository::delete);
        flush(reservation);
        domainEvents.collectFrom(reservation);
    }

    private void flush(StockReservation reservation) {
        try {
            panacheRepository.flush();
        } catch (OptimisticLockException e) {
            throw new ConcurrentUpdateException("Reservation", reservation.getId());
        }
    }
}
