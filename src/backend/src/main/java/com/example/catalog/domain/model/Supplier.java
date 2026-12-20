package com.example.catalog.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Fornitore del catalogo, persistito su MongoDB.
 * <p>
 * Livello 1 (no DDD): oggetto dati senza comportamento, come {@link Product}.
 * L'id e' una stringa opaca: il core non sa che nell'adapter e' un ObjectId.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Supplier {

    private String id;
    private String code;
    private String name;
    private String email;
    /** Codice paese ISO 3166-1 alpha-2, maiuscolo. */
    private String country;
    /** Categorie merceologiche fornite (minuscole). */
    private List<String> categories = new ArrayList<>();
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;

    /** Identita' basata sull'id (null = non ancora persistito): non usare @EqualsAndHashCode. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Supplier other)) return false;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
