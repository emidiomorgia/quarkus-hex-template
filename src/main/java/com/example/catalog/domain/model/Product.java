package com.example.catalog.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Modello del core applicativo.
 * <p>
 * Livello 1 (no DDD): e' un semplice oggetto dati senza comportamento di dominio.
 * Non dipende da JPA ne' da altri framework: la mappatura verso la tabella
 * avviene nell'adapter di persistenza.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    private Long id;
    private String sku;
    private String name;
    private String description;
    private String category;
    private BigDecimal price;
    private int stock;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;

    /** Identita' basata sull'id (null = non ancora persistito): non usare @EqualsAndHashCode. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product other)) return false;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
