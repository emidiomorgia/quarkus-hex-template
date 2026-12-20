package com.example.catalog.adapter.out.persistence.jpa.repository;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Repository tecnico Panache, usato solo dall'adapter.
 * Non va confuso con la port {@code ProductRepository} dell'application layer.
 */
@ApplicationScoped
public class ProductPanacheRepository implements PanacheRepository<ProductEntity> {
}
