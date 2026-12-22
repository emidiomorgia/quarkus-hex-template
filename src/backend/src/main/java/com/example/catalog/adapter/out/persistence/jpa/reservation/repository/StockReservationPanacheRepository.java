package com.example.catalog.adapter.out.persistence.jpa.reservation.repository;

import com.example.catalog.adapter.out.persistence.jpa.reservation.entity.StockReservationEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class StockReservationPanacheRepository implements PanacheRepositoryBase<StockReservationEntity, UUID> {

    public long sumQuantity(String sku, String customerCode, UUID excludedId) {
        return getEntityManager().createQuery("""
                        select coalesce(sum(r.quantity), 0) from StockReservationEntity r
                        where r.sku = :sku and r.customerCode = :customerCode and r.id <> :excludedId
                        """, Long.class)
                .setParameter("sku", sku)
                .setParameter("customerCode", customerCode)
                .setParameter("excludedId", excludedId)
                .getSingleResult();
    }
}
