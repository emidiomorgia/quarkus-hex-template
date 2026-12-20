package com.example.catalog.application.port.out.reactive;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.domain.model.Supplier;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

import java.util.Optional;

/**
 * Port di uscita reattiva verso la persistenza dei fornitori: stesso contratto di
 * {@link com.example.catalog.application.port.out.SupplierRepository}, con risultati asincroni.
 */
public interface ReactiveSupplierRepository {

    Uni<PageResult<Supplier>> search(SupplierSearchCriteria criteria, PageRequest pageRequest);

    Multi<Supplier> stream(SupplierSearchCriteria criteria, String sortBy, SortDirection direction);

    /** Un id inesistente o non valido per lo store restituisce Optional.empty(). */
    Uni<Optional<Supplier>> findById(String id);

    Uni<Boolean> existsByCode(String code);

    /** Inserisce se id == null, altrimenti aggiorna. Codice duplicato: fallisce con DuplicateSupplierCodeException. */
    Uni<Supplier> save(Supplier supplier);

    /** @return true se il documento esisteva ed e' stato cancellato */
    Uni<Boolean> deleteById(String id);
}
