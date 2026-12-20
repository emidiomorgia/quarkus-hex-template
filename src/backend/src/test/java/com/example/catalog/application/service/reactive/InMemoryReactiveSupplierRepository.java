package com.example.catalog.application.service.reactive;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.application.port.out.reactive.ReactiveSupplierRepository;
import com.example.catalog.application.service.InMemorySupplierRepository;
import com.example.catalog.domain.model.Supplier;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

import java.util.Optional;

/**
 * Fake della port reattiva: delega al fake in memoria dello stack bloccante e avvolge i risultati in Uni/Multi.
 * Ogni operazione e' lazy ({@code item(Supplier)}): viene eseguita alla sottoscrizione, come un driver reale.
 */
public class InMemoryReactiveSupplierRepository implements ReactiveSupplierRepository {

    private final InMemorySupplierRepository delegate = new InMemorySupplierRepository();

    @Override
    public Uni<PageResult<Supplier>> search(SupplierSearchCriteria criteria, PageRequest pageRequest) {
        return Uni.createFrom().item(() -> delegate.search(criteria, pageRequest));
    }

    @Override
    public Multi<Supplier> stream(SupplierSearchCriteria criteria, String sortBy, SortDirection direction) {
        return Multi.createFrom().iterable(() ->
                delegate.search(criteria, new PageRequest(0, Integer.MAX_VALUE, sortBy, direction)).content().iterator());
    }

    @Override
    public Uni<Optional<Supplier>> findById(String id) {
        return Uni.createFrom().item(() -> delegate.findById(id));
    }

    @Override
    public Uni<Boolean> existsByCode(String code) {
        return Uni.createFrom().item(() -> delegate.existsByCode(code));
    }

    @Override
    public Uni<Supplier> save(Supplier supplier) {
        return Uni.createFrom().item(() -> delegate.save(supplier));
    }

    @Override
    public Uni<Boolean> deleteById(String id) {
        return Uni.createFrom().item(() -> delegate.deleteById(id));
    }

    public int size() {
        return delegate.size();
    }
}
