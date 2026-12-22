package com.example.catalog.adapter.out.persistence.jpa.reservation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "stock_item")
public class StockItemEntity {

    @Id
    @Column(name = "sku", length = 64)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(name = "on_hand", nullable = false)
    private int onHand;

    @Column(name = "allocated", nullable = false)
    private int allocated;

    /** Lock ottimistico: serializza di fatto le prenotazioni concorrenti sullo stesso SKU. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
