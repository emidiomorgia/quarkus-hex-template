package com.example.catalog.adapter.out.persistence.jpa.reactive.repository;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import io.quarkus.hibernate.reactive.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Repository tecnico Panache reattivo (Hibernate Reactive) sulla stessa entity dello stack bloccante.
 * Tutti i metodi restituiscono {@code Uni} e richiedono una sessione reattiva ({@code @WithSession}/transazione).
 */
@ApplicationScoped
public class ReactiveProductPanacheRepository implements PanacheRepository<ProductEntity> {
}
