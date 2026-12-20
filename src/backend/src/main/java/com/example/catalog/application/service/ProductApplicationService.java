package com.example.catalog.application.service;

import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.DeleteProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.mapper.ProductCommandMapper;
import com.example.catalog.application.mapper.ProductResultMapper;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.port.in.ProductUseCase;
import com.example.catalog.application.port.out.ProductEventPublisher;
import com.example.catalog.application.port.out.ProductRepository;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.application.query.GetProductByIdQuery;
import com.example.catalog.application.query.SearchProductsQuery;
import com.example.catalog.domain.exception.DuplicateSkuException;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.time.Clock;

/**
 * Application service: orchestra il caso d'uso.
 * <p>
 * Flusso: command/query  ->  port di uscita (repository)  ->  Product
 *         ->  ProductResult  ->  adapter di ingresso.
 * <p>
 * Alla creazione pubblica l'integration event tramite {@link ProductEventPublisher}:
 * chiamata diretta alla port, nessun domain event (livello 1).
 * <p>
 * Dipende solo da interfacce (port) e dal modello: e' testabile senza Quarkus.
 * Le uniche annotazioni di framework sono CDI e JTA, scelta pragmatica in Quarkus.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ProductApplicationService implements ProductUseCase {

    private final ProductRepository productRepository;
    private final ProductCommandMapper commandMapper;
    private final ProductResultMapper resultMapper;
    private final ProductEventPublisher eventPublisher;
    private final Clock clock;

    // ---------------------------------------------------------------- query

    @Override
    public PageResult<ProductResult> search(SearchProductsQuery query) {
        var criteria = new ProductSearchCriteria(
                query.name(), query.category(), query.minPrice(), query.maxPrice(), query.active());
        var pageRequest = new PageRequest(query.page(), query.size(), query.sortBy(), query.direction());

        return productRepository.search(criteria, pageRequest)
                .map(resultMapper::toResult);
    }

    @Override
    public ProductResult getById(GetProductByIdQuery query) {
        return resultMapper.toResult(load(query.id()));
    }

    // -------------------------------------------------------------- command

    @Override
    @Transactional
    public ProductResult create(CreateProductCommand command) {
        if (productRepository.existsBySku(command.sku())) {
            throw new DuplicateSkuException(command.sku());
        }
        Product saved = productRepository.save(commandMapper.toNewProduct(command, clock.instant()));
        eventPublisher.publishCreated(saved);
        return resultMapper.toResult(saved);
    }

    @Override
    @Transactional
    public ProductResult replace(ReplaceProductCommand command) {
        Product product = load(command.id());
        ensureSkuAvailable(product, command.sku());

        commandMapper.replace(command, clock.instant(), product);

        return resultMapper.toResult(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductResult patch(PatchProductCommand command) {
        Product product = load(command.id());

        if (command.sku() != null) {
            ensureSkuAvailable(product, command.sku());
        }
        commandMapper.patch(command, clock.instant(), product);

        return resultMapper.toResult(productRepository.save(product));
    }

    @Override
    @Transactional
    public void delete(DeleteProductCommand command) {
        if (!productRepository.deleteById(command.id())) {
            throw new ProductNotFoundException(command.id());
        }
    }

    // -------------------------------------------------------------- support

    private Product load(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private void ensureSkuAvailable(Product current, String requestedSku) {
        if (!current.getSku().equals(requestedSku) && productRepository.existsBySku(requestedSku)) {
            throw new DuplicateSkuException(requestedSku);
        }
    }
}
