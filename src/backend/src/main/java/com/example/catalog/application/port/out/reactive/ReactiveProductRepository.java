package com.example.catalog.application.port.out.reactive;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

import java.util.Optional;

/**
 * Port di uscita reattiva verso la persistenza dei prodotti: stesso contratto di
 * {@link com.example.catalog.application.port.out.ProductRepository}, con risultati asincroni.
 * Le scritture vanno eseguite dentro {@link ReactiveTransactions#inTransaction}.
 */
public interface ReactiveProductRepository {

    Uni<PageResult<Product>> search(ProductSearchCriteria criteria, PageRequest pageRequest);

    Multi<Product> stream(ProductSearchCriteria criteria, String sortBy, SortDirection direction);

    Uni<Optional<Product>> findById(Long id);

    Uni<Boolean> existsBySku(String sku);

    /** Inserisce se id == null, altrimenti aggiorna. Restituisce lo stato persistito. */
    Uni<Product> save(Product product);

    /** @return true se il record esisteva ed e' stato cancellato */
    Uni<Boolean> deleteById(Long id);
}
