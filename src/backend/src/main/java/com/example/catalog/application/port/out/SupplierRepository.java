package com.example.catalog.application.port.out;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.domain.model.Supplier;

import java.util.Optional;

/**
 * Port di uscita (driven port) verso la persistenza dei fornitori.
 * Lavora solo con il modello {@link Supplier}; l'adapter MongoDB lo traduce in documento.
 */
public interface SupplierRepository {

    PageResult<Supplier> search(SupplierSearchCriteria criteria, PageRequest pageRequest);

    /** Un id inesistente o non valido per lo store restituisce Optional.empty(). */
    Optional<Supplier> findById(String id);

    boolean existsByCode(String code);

    /** Inserisce se id == null, altrimenti aggiorna. Restituisce lo stato persistito. */
    Supplier save(Supplier supplier);

    /** @return true se il documento esisteva ed e' stato cancellato */
    boolean deleteById(String id);
}
