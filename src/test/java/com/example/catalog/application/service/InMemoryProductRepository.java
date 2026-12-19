package com.example.catalog.application.service;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductRepository;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.model.Product;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/**
 * Fake della port di uscita: permette di testare l'application service
 * senza database e senza librerie di mocking. E' il vantaggio diretto
 * dell'aver isolato la persistenza dietro un'interfaccia.
 */
public class InMemoryProductRepository implements ProductRepository {

    private final Map<Long, Product> store = new LinkedHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public PageResult<Product> search(ProductSearchCriteria c, PageRequest pr) {
        Predicate<Product> filter = p -> true;
        if (c.name() != null) {
            String needle = c.name().toLowerCase(Locale.ROOT);
            filter = filter.and(p -> p.getName().toLowerCase(Locale.ROOT).contains(needle));
        }
        if (c.category() != null) filter = filter.and(p -> p.getCategory().equalsIgnoreCase(c.category()));
        if (c.minPrice() != null) filter = filter.and(p -> p.getPrice().compareTo(c.minPrice()) >= 0);
        if (c.maxPrice() != null) filter = filter.and(p -> p.getPrice().compareTo(c.maxPrice()) <= 0);
        if (c.active() != null) filter = filter.and(p -> p.isActive() == c.active());

        Comparator<Product> comparator = switch (pr.sortBy() == null ? "" : pr.sortBy()) {
            case "price" -> Comparator.comparing(Product::getPrice);
            case "sku" -> Comparator.comparing(Product::getSku);
            case "createdAt" -> Comparator.comparing(Product::getCreatedAt);
            case "name" -> Comparator.comparing(Product::getName);
            default -> Comparator.comparing(Product::getId);
        };
        if (pr.direction() == SortDirection.DESC) comparator = comparator.reversed();

        List<Product> all = store.values().stream().filter(filter).sorted(comparator).map(this::copy).toList();
        List<Product> pageContent = all.stream()
                .skip((long) pr.page() * pr.size())
                .limit(pr.size())
                .toList();
        return new PageResult<>(pageContent, all.size(), pr.page(), pr.size());
    }

    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(store.get(id)).map(this::copy);
    }

    @Override
    public boolean existsBySku(String sku) {
        return store.values().stream().anyMatch(p -> p.getSku().equals(sku));
    }

    @Override
    public Product save(Product product) {
        Product toStore = copy(product);
        if (toStore.getId() == null) {
            toStore.setId(sequence.incrementAndGet());
        }
        store.put(toStore.getId(), toStore);
        return copy(toStore);
    }

    @Override
    public boolean deleteById(Long id) {
        return store.remove(id) != null;
    }

    public int size() {
        return store.size();
    }

    /** Copia difensiva: simula il confine di persistenza (nessun riferimento condiviso). */
    private Product copy(Product p) {
        return new Product(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getCategory(),
                p.getPrice(), p.getStock(), p.isActive(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
