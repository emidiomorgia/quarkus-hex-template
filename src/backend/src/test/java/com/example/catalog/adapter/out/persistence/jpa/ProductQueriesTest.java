package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import io.quarkus.panache.common.Sort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Filtro e ordinamento condivisi dagli adapter JPA bloccante e reattivo. */
class ProductQueriesTest {

    @Test
    void no_criteria_gives_empty_where() {
        var where = ProductQueries.where(new ProductSearchCriteria(null, null, null, null, null));

        assertTrue(where.isEmpty());
        assertTrue(where.params().isEmpty());
    }

    @Test
    void all_criteria_in_and_with_lowercase_text() {
        var where = ProductQueries.where(new ProductSearchCriteria(
                "MoUse", "PERIPHERALS", BigDecimal.ONE, BigDecimal.TEN, true));

        assertEquals("lower(name) like :name and lower(category) = :category and price >= :minPrice "
                + "and price <= :maxPrice and active = :active", where.hql());
        assertEquals(Map.of("name", "%mouse%", "category", "peripherals", "minPrice", BigDecimal.ONE,
                "maxPrice", BigDecimal.TEN, "active", true), where.params());
    }

    @Test
    void sort_uses_whitelist_and_id_as_tiebreaker() {
        Sort sort = ProductQueries.sort(new PageRequest(0, 10, "price", SortDirection.DESC));

        assertEquals(2, sort.getColumns().size());
        assertEquals("price", sort.getColumns().get(0).getName());
        assertEquals(Sort.Direction.Descending, sort.getColumns().get(0).getDirection());
        assertEquals("id", sort.getColumns().get(1).getName());
    }

    @Test
    void missing_sort_field_falls_back_to_id() {
        Sort sort = ProductQueries.sort(new PageRequest(0, 10, null, SortDirection.ASC));

        assertEquals("id", sort.getColumns().get(0).getName());
    }

    @Test
    void unknown_sort_field_falls_back_to_id() {
        Sort sort = ProductQueries.sort(new PageRequest(0, 10, "drop table", SortDirection.ASC));

        assertEquals("id", sort.getColumns().get(0).getName());
    }
}
