package com.example.catalog.adapter.out.persistence.jpa.reservation.repository;

import com.example.catalog.adapter.out.persistence.jpa.reservation.entity.StockItemEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class StockItemPanacheRepository implements PanacheRepositoryBase<StockItemEntity, String> {
}
