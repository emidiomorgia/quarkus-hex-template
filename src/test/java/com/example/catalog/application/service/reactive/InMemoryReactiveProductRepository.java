package com.example.catalog.application.service.reactive;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.application.port.out.reactive.ReactiveProductRepository;
import com.example.catalog.application.service.InMemoryProductRepository;
import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

import java.util.Optional;

/**
 * Fake della port reattiva: delega al fake in memoria dello stack bloccante e avvolge i risultati in Uni/Multi.
 * Ogni operazione e' lazy ({@code item(Supplier)}): viene eseguita alla sottoscrizione, come un driver reale.
 */
public class InMemoryReactiveProductRepository implements ReactiveProductRepository {

    private final InMemoryProductRepository delegate = new InMemoryProductRepository();

    @Override
    public Uni<PageResult<Product>> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
        return Uni.createFrom().item(() -> delegate.search(criteria, pageRequest));
    }

    @Override
    public Multi<Product> stream(ProductSearchCriteria criteria, String sortBy, SortDirection direction) {
        return Multi.createFrom().iterable(() ->
                delegate.search(criteria, new PageRequest(0, Integer.MAX_VALUE, sortBy, direction)).content().iterator());
    }

    @Override
    public Uni<Optional<Product>> findById(Long id) {
        return Uni.createFrom().item(() -> delegate.findById(id));
    }

    @Override
    public Uni<Boolean> existsBySku(String sku) {
        return Uni.createFrom().item(() -> delegate.existsBySku(sku));
    }

    @Override
    public Uni<Product> save(Product product) {
        return Uni.createFrom().item(() -> delegate.save(product));
    }

    @Override
    public Uni<Boolean> deleteById(Long id) {
        return Uni.createFrom().item(() -> delegate.deleteById(id));
    }

    public int size() {
        return delegate.size();
    }
}
