package com.example.catalog.adapter.out.persistence.jpa.reservation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Lo SKU e' un semplice riferimento per identita': nessuna associazione JPA tra i due aggregati. */
@Getter
@Setter
@Entity
@Table(name = "stock_reservation")
public class StockReservationEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "sku", nullable = false, updatable = false, length = 64)
    private String sku;

    @Column(name = "customer_code", nullable = false, updatable = false, length = 64)
    private String customerCode;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "note", length = 500)
    private String note;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
