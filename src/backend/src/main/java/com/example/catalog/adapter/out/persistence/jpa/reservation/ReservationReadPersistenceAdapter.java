package com.example.catalog.adapter.out.persistence.jpa.reservation;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.reservation.port.ReservationReadRepository;
import com.example.catalog.application.reservation.view.ReservationView;
import com.example.catalog.application.reservation.view.StockItemView;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lato lettura: proiezioni HQL direttamente nelle view, senza entity gestite ne' aggregati. */
@ApplicationScoped
@RequiredArgsConstructor
public class ReservationReadPersistenceAdapter implements ReservationReadRepository {

    private static final String RESERVATION_VIEW = """
            select new com.example.catalog.application.reservation.view.ReservationView(
                r.id, r.sku, s.productName, r.customerCode, r.quantity, r.note, r.createdAt, r.updatedAt)
            from StockReservationEntity r join StockItemEntity s on s.sku = r.sku
            """;

    private static final String STOCK_ITEM_VIEW = """
            select new com.example.catalog.application.reservation.view.StockItemView(
                s.sku, s.productName, s.onHand, s.allocated, s.createdAt, s.updatedAt)
            from StockItemEntity s
            """;

    /** Whitelist campo logico -> attributo JPA, evita injection nell'ORDER BY. */
    private static final Map<String, String> SORTABLE_FIELDS = Map.of(
            "createdAt", "r.createdAt",
            "sku", "r.sku",
            "customerCode", "r.customerCode",
            "quantity", "r.quantity");

    private final EntityManager entityManager;

    @Override
    public Optional<ReservationView> findReservation(UUID id) {
        return entityManager.createQuery(RESERVATION_VIEW + " where r.id = :id", ReservationView.class)
                .setParameter("id", id)
                .getResultStream().findFirst();
    }

    @Override
    public PageResult<ReservationView> searchReservations(String sku, String customerCode, PageRequest page) {
        Map<String, Object> params = new HashMap<>();
        String where = " where 1 = 1";
        if (sku != null) {
            where += " and lower(r.sku) like :sku escape '!'";
            params.put("sku", contains(sku));
        }
        if (customerCode != null) {
            where += " and lower(r.customerCode) like :customerCode escape '!'";
            params.put("customerCode", contains(customerCode));
        }
        String field = page.sortBy() == null ? "r.createdAt" : SORTABLE_FIELDS.getOrDefault(page.sortBy(), "r.createdAt");
        String direction = page.direction() == SortDirection.DESC ? " desc" : " asc";
        // "id" come secondo criterio rende la paginazione deterministica
        String orderBy = " order by " + field + direction + ", r.id asc";

        return search(RESERVATION_VIEW + where + orderBy, ReservationView.class,
                "select count(r) from StockReservationEntity r" + where, params, page);
    }

    @Override
    public Optional<StockItemView> findStockItem(String sku) {
        return entityManager.createQuery(STOCK_ITEM_VIEW + " where s.sku = :sku", StockItemView.class)
                .setParameter("sku", sku)
                .getResultStream().findFirst();
    }

    @Override
    public PageResult<StockItemView> searchStockItems(String sku, PageRequest page) {
        String where = sku == null ? "" : " where lower(s.sku) like :sku escape '!'";
        Map<String, Object> params = sku == null ? Map.of() : Map.of("sku", contains(sku));

        return search(STOCK_ITEM_VIEW + where + " order by s.sku asc", StockItemView.class,
                "select count(s) from StockItemEntity s" + where, params, page);
    }

    private <T> PageResult<T> search(String hql, Class<T> type, String countHql, Map<String, Object> params,
                                     PageRequest page) {
        TypedQuery<T> query = entityManager.createQuery(hql, type);
        TypedQuery<Long> count = entityManager.createQuery(countHql, Long.class);
        params.forEach((name, value) -> {
            query.setParameter(name, value);
            count.setParameter(name, value);
        });
        List<T> content = query
                .setFirstResult(Math.multiplyExact(page.page(), page.size()))
                .setMaxResults(page.size())
                .getResultList();
        return new PageResult<>(content, count.getSingleResult(), page.page(), page.size());
    }

    /** "_" e' ammesso negli SKU: senza escape in LIKE varrebbe come carattere jolly. */
    private static String contains(String value) {
        String escaped = value.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }
}
