package com.example.catalog.application.service.reactive;

import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.DeleteProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.mapper.ProductCommandMapper;
import com.example.catalog.application.mapper.ProductResultMapper;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.port.in.reactive.ReactiveProductUseCase;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.application.port.out.reactive.ReactiveProductEventPublisher;
import com.example.catalog.application.port.out.reactive.ReactiveProductRepository;
import com.example.catalog.application.port.out.reactive.ReactiveTransactions;
import com.example.catalog.application.query.GetProductByIdQuery;
import com.example.catalog.application.query.SearchProductsQuery;
import com.example.catalog.domain.exception.DuplicateSkuException;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.time.Clock;

/**
 * Versione reattiva di {@link com.example.catalog.application.service.ProductApplicationService}:
 * stesse regole, stessi mapper, stesse eccezioni. Cambia solo la composizione: invece di istruzioni in
 * sequenza su un thread, una pipeline di {@link Uni} ({@code chain} = passo asincrono successivo,
 * {@code map} = trasformazione sincrona, {@code invoke} = effetto collaterale). Un'eccezione lanciata in un
 * passo diventa il fallimento del Uni e arriva all'adapter REST come nello stack bloccante.
 * <p>
 * Le scritture girano dentro {@link ReactiveTransactions#inTransaction}; la pubblicazione dell'integration
 * event e' concatenata dopo quel Uni, quindi avviene solo a transazione confermata.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReactiveProductApplicationService implements ReactiveProductUseCase {

    private final ReactiveProductRepository productRepository;
    private final ReactiveTransactions transactions;
    private final ProductCommandMapper commandMapper;
    private final ProductResultMapper resultMapper;
    private final ReactiveProductEventPublisher eventPublisher;
    private final Clock clock;

    // ---------------------------------------------------------------- query

    @Override
    public Uni<PageResult<ProductResult>> search(SearchProductsQuery query) {
        var pageRequest = new PageRequest(query.page(), query.size(), query.sortBy(), query.direction());
        return productRepository.search(criteria(query), pageRequest)
                .map(page -> page.map(resultMapper::toResult));
    }

    @Override
    public Multi<ProductResult> stream(SearchProductsQuery query) {
        return productRepository.stream(criteria(query), query.sortBy(), query.direction())
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<ProductResult> getById(GetProductByIdQuery query) {
        return load(query.id()).map(resultMapper::toResult);
    }

    // -------------------------------------------------------------- command

    @Override
    public Uni<ProductResult> create(CreateProductCommand command) {
        return transactions.inTransaction(() -> productRepository.existsBySku(command.sku())
                        .chain(exists -> {
                            if (exists) {
                                throw new DuplicateSkuException(command.sku());
                            }
                            return productRepository.save(commandMapper.toNewProduct(command, clock.instant()));
                        }))
                // fuori dalla transazione: si arriva qui solo dopo il commit
                .call(eventPublisher::publishCreated)
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<ProductResult> replace(ReplaceProductCommand command) {
        return transactions.inTransaction(() -> load(command.id())
                        .call(product -> ensureSkuAvailable(product, command.sku()))
                        .invoke(product -> commandMapper.replace(command, clock.instant(), product))
                        .chain(productRepository::save))
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<ProductResult> patch(PatchProductCommand command) {
        return transactions.inTransaction(() -> load(command.id())
                        .call(product -> command.sku() == null
                                ? Uni.createFrom().voidItem()
                                : ensureSkuAvailable(product, command.sku()))
                        .invoke(product -> commandMapper.patch(command, clock.instant(), product))
                        .chain(productRepository::save))
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<Void> delete(DeleteProductCommand command) {
        return transactions.inTransaction(() -> productRepository.deleteById(command.id()))
                .invoke(deleted -> {
                    if (!deleted) {
                        throw new ProductNotFoundException(command.id());
                    }
                })
                .replaceWithVoid();
    }

    // -------------------------------------------------------------- support

    private static ProductSearchCriteria criteria(SearchProductsQuery query) {
        return new ProductSearchCriteria(
                query.name(), query.category(), query.minPrice(), query.maxPrice(), query.active());
    }

    private Uni<Product> load(Long id) {
        return productRepository.findById(id)
                .map(found -> found.orElseThrow(() -> new ProductNotFoundException(id)));
    }

    private Uni<Void> ensureSkuAvailable(Product current, String requestedSku) {
        if (current.getSku().equals(requestedSku)) {
            return Uni.createFrom().voidItem();
        }
        return productRepository.existsBySku(requestedSku)
                .invoke(exists -> {
                    if (exists) {
                        throw new DuplicateSkuException(requestedSku);
                    }
                })
                .replaceWithVoid();
    }
}
