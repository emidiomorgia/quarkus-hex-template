package com.example.catalog.application.service;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierRepository;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.domain.model.Supplier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/**
 * Fake della port di uscita dei fornitori: l'application service si testa senza
 * MongoDB, esattamente come per i prodotti. Gli id sono stringhe opache ("s1", "s2"...).
 */
public class InMemorySupplierRepository implements SupplierRepository {

    private final Map<String, Supplier> store = new LinkedHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public PageResult<Supplier> search(SupplierSearchCriteria c, PageRequest pr) {
        Predicate<Supplier> filter = s -> true;
        if (c.name() != null) {
            String needle = c.name().toLowerCase(Locale.ROOT);
            filter = filter.and(s -> s.getName().toLowerCase(Locale.ROOT).contains(needle));
        }
        if (c.country() != null) filter = filter.and(s -> s.getCountry().equals(c.country()));
        if (c.category() != null) filter = filter.and(s -> s.getCategories().contains(c.category()));
        if (c.active() != null) filter = filter.and(s -> s.isActive() == c.active());

        Comparator<Supplier> comparator = switch (pr.sortBy() == null ? "" : pr.sortBy()) {
            case "code" -> Comparator.comparing(Supplier::getCode);
            case "createdAt" -> Comparator.comparing(Supplier::getCreatedAt);
            case "name" -> Comparator.comparing(Supplier::getName);
            default -> Comparator.comparing(s -> Long.parseLong(s.getId().substring(1)));
        };
        if (pr.direction() == SortDirection.DESC) comparator = comparator.reversed();

        List<Supplier> all = store.values().stream().filter(filter).sorted(comparator).map(this::copy).toList();
        List<Supplier> pageContent = all.stream()
                .skip((long) pr.page() * pr.size())
                .limit(pr.size())
                .toList();
        return new PageResult<>(pageContent, all.size(), pr.page(), pr.size());
    }

    @Override
    public Optional<Supplier> findById(String id) {
        return Optional.ofNullable(store.get(id)).map(this::copy);
    }

    @Override
    public boolean existsByCode(String code) {
        return store.values().stream().anyMatch(s -> s.getCode().equals(code));
    }

    @Override
    public Supplier save(Supplier supplier) {
        Supplier toStore = copy(supplier);
        if (toStore.getId() == null) {
            toStore.setId("s" + sequence.incrementAndGet());
        }
        store.put(toStore.getId(), toStore);
        return copy(toStore);
    }

    @Override
    public boolean deleteById(String id) {
        return store.remove(id) != null;
    }

    public int size() {
        return store.size();
    }

    /** Copia difensiva, lista compresa: simula il confine di persistenza. */
    private Supplier copy(Supplier s) {
        return new Supplier(s.getId(), s.getCode(), s.getName(), s.getEmail(), s.getCountry(),
                new ArrayList<>(s.getCategories()), s.isActive(), s.getCreatedAt(), s.getUpdatedAt());
    }
}
