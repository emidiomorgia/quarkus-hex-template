package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import io.quarkus.panache.common.Sort;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Costruzione di filtro HQL e ordinamento della ricerca prodotti, condivisa dall'adapter bloccante
 * (Hibernate ORM Panache) e da quello reattivo (Hibernate Reactive Panache): le due API accettano
 * la stessa stringa HQL, gli stessi parametri e lo stesso {@link Sort}.
 */
public final class ProductQueries {

    /** Whitelist campo logico -> attributo JPA, evita injection nell'ORDER BY. */
    private static final Map<String, String> SORTABLE_FIELDS = Map.of(
            "name", "name",
            "price", "price",
            "sku", "sku",
            "createdAt", "createdAt");

    private ProductQueries() {
    }

    /** Condizioni in AND; {@code hql} vuota se non c'e' alcun filtro. */
    public record Where(String hql, Map<String, Object> params) {

        public boolean isEmpty() {
            return hql.isEmpty();
        }
    }

    public static Where where(ProductSearchCriteria criteria) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> params = new HashMap<>();

        if (criteria.name() != null) {
            conditions.add("lower(name) like :name");
            params.put("name", "%" + criteria.name().toLowerCase(Locale.ROOT) + "%");
        }
        if (criteria.category() != null) {
            conditions.add("lower(category) = :category");
            params.put("category", criteria.category().toLowerCase(Locale.ROOT));
        }
        if (criteria.minPrice() != null) {
            conditions.add("price >= :minPrice");
            params.put("minPrice", criteria.minPrice());
        }
        if (criteria.maxPrice() != null) {
            conditions.add("price <= :maxPrice");
            params.put("maxPrice", criteria.maxPrice());
        }
        if (criteria.active() != null) {
            conditions.add("active = :active");
            params.put("active", criteria.active());
        }
        return new Where(String.join(" and ", conditions), params);
    }

    public static Sort sort(PageRequest pageRequest) {
        String field = pageRequest.sortBy() == null ? "id" : SORTABLE_FIELDS.getOrDefault(pageRequest.sortBy(), "id");
        Sort.Direction direction = pageRequest.direction() == SortDirection.DESC
                ? Sort.Direction.Descending
                : Sort.Direction.Ascending;
        // "id" come secondo criterio rende la paginazione deterministica
        return Sort.by(field, direction).and("id", Sort.Direction.Ascending);
    }
}
