package com.example.catalog.application.port.out;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.domain.model.Product;

import java.util.Optional;

/**
 * Port di uscita (driven port) verso la persistenza.
 * <p>
 * Lavora solo con il modello {@link Product}: l'adapter si occupa di tradurlo
 * nell'entity JPA e viceversa.
 */
public interface ProductRepository {

    PageResult<Product> search(ProductSearchCriteria criteria, PageRequest pageRequest);

    Optional<Product> findById(Long id);

    boolean existsBySku(String sku);

    /** Inserisce se id == null, altrimenti aggiorna. Restituisce lo stato persistito. */
    Product save(Product product);

    /** @return true se il record esisteva ed e' stato cancellato */
    boolean deleteById(Long id);
}
