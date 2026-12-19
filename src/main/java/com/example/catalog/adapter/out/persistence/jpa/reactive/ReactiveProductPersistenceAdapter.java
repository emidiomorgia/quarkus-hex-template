package com.example.catalog.adapter.out.persistence.jpa.reactive;

import com.example.catalog.adapter.out.persistence.jpa.ProductQueries;
import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.adapter.out.persistence.jpa.mapper.ProductEntityMapper;
import com.example.catalog.adapter.out.persistence.jpa.reactive.repository.ReactiveProductPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.application.port.out.reactive.ReactiveProductRepository;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.hibernate.reactive.panache.PanacheQuery;
import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

/**
 * Driven adapter reattivo: implementa {@link ReactiveProductRepository} con Hibernate Reactive Panache
 * sulla stessa tabella e la stessa entity dell'adapter bloccante. Stessa HQL ({@link ProductQueries}),
 * stesso mapper.
 * <p>
 * {@code @WithSession}: apre una sessione reattiva per la durata del Uni, o riusa quella gia' aperta dalla
 * transazione del chiamante ({@code ReactiveTransactions}).
 * <p>
 * Una sessione Hibernate Reactive non ammette operazioni concorrenti: lista e conteggio della ricerca sono
 * concatenati con {@code chain}, non combinati in parallelo (con MongoDB invece si puo').
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReactiveProductPersistenceAdapter implements ReactiveProductRepository {

    private final ReactiveProductPanacheRepository panacheRepository;
    private final ProductEntityMapper mapper;

    @Override
    @WithSession
    public Uni<PageResult<Product>> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
        PanacheQuery<ProductEntity> query = find(criteria, ProductQueries.sort(pageRequest))
                .page(Page.of(pageRequest.page(), pageRequest.size()));

        return query.list()
                .chain(entities -> query.count()
                        .map(total -> new PageResult<>(toDomain(entities), total, pageRequest.page(), pageRequest.size())));
    }

    /**
     * Hibernate Reactive non offre un cursore in streaming: la query carica la lista e la emette come {@link Multi}.
     * L'API e' a flusso, la memoria no (lo streaming vero c'e' nell'adapter MongoDB reattivo).
     * {@code @WithSession} vale solo per i metodi che restituiscono Uni: qui la sessione si apre in modo programmatico.
     */
    @Override
    public Multi<Product> stream(ProductSearchCriteria criteria, String sortBy, SortDirection direction) {
        Sort sort = ProductQueries.sort(new PageRequest(0, 1, sortBy, direction));
        return Panache.withSession(() -> find(criteria, sort).list())
                .onItem().transformToMulti(entities -> Multi.createFrom().iterable(entities))
                .map(mapper::toDomain);
    }

    @Override
    @WithSession
    public Uni<Optional<Product>> findById(Long id) {
        return panacheRepository.findById(id)
                .map(entity -> Optional.ofNullable(entity).map(mapper::toDomain));
    }

    @Override
    @WithSession
    public Uni<Boolean> existsBySku(String sku) {
        return panacheRepository.count("sku", sku).map(count -> count > 0);
    }

    @Override
    @WithSession
    public Uni<Product> save(Product product) {
        if (product.getId() == null) {
            var entity = new ProductEntity();
            mapper.copyToEntity(product, entity);
            return panacheRepository.persistAndFlush(entity).map(mapper::toDomain);
        }
        // Entity managed nella sessione: le modifiche vengono scritte al flush
        return panacheRepository.findById(product.getId())
                .onItem().ifNull().failWith(() -> new ProductNotFoundException(product.getId()))
                .invoke(entity -> mapper.copyToEntity(product, entity))
                .call(entity -> panacheRepository.flush())
                .map(mapper::toDomain);
    }

    @Override
    @WithSession
    public Uni<Boolean> deleteById(Long id) {
        return panacheRepository.deleteById(id);
    }

    // -------------------------------------------------------------- support

    private PanacheQuery<ProductEntity> find(ProductSearchCriteria criteria, Sort sort) {
        ProductQueries.Where where = ProductQueries.where(criteria);
        return where.isEmpty()
                ? panacheRepository.findAll(sort)
                : panacheRepository.find(where.hql(), sort, where.params());
    }

    private List<Product> toDomain(List<ProductEntity> entities) {
        return entities.stream().map(mapper::toDomain).toList();
    }
}
