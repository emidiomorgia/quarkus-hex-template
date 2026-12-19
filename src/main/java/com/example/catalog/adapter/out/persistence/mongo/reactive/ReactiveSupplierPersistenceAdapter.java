package com.example.catalog.adapter.out.persistence.mongo.reactive;

import com.example.catalog.adapter.out.persistence.mongo.SupplierQueries;
import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import com.example.catalog.adapter.out.persistence.mongo.mapper.SupplierDocumentMapper;
import com.example.catalog.adapter.out.persistence.mongo.reactive.repository.ReactiveSupplierPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.application.port.out.reactive.ReactiveSupplierRepository;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.model.Supplier;
import io.quarkus.mongodb.panache.reactive.ReactivePanacheQuery;
import io.quarkus.panache.common.Page;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Optional;

/**
 * Driven adapter reattivo: implementa {@link ReactiveSupplierRepository} con MongoDB Panache reattivo sulla stessa
 * collection dell'adapter bloccante. Stessi filtri e ordinamenti ({@link SupplierQueries}), stesso mapper.
 * <p>
 * Il client MongoDB reattivo ammette operazioni concorrenti: nella ricerca lista e conteggio partono in parallelo
 * con {@code Uni.combine()} (con Hibernate Reactive non si puo'). Lo {@link #stream} usa un vero cursore.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReactiveSupplierPersistenceAdapter implements ReactiveSupplierRepository {

    private final ReactiveSupplierPanacheRepository panacheRepository;
    private final SupplierDocumentMapper mapper;

    @Override
    public Uni<PageResult<Supplier>> search(SupplierSearchCriteria criteria, PageRequest pageRequest) {
        ReactivePanacheQuery<SupplierDocument> query = panacheRepository
                .find(SupplierQueries.toFilter(criteria), SupplierQueries.toSort(pageRequest))
                .page(Page.of(pageRequest.page(), pageRequest.size()));

        return Uni.combine().all().unis(query.list(), query.count())
                .with((documents, total) -> new PageResult<>(
                        documents.stream().map(mapper::toDomain).toList(),
                        total, pageRequest.page(), pageRequest.size()));
    }

    /** Streaming vero: i documenti arrivano dal cursore MongoDB man mano, con backpressure. */
    @Override
    public Multi<Supplier> stream(SupplierSearchCriteria criteria, String sortBy, SortDirection direction) {
        return panacheRepository
                .find(SupplierQueries.toFilter(criteria), SupplierQueries.toSort(new PageRequest(0, 1, sortBy, direction)))
                .stream()
                .map(mapper::toDomain);
    }

    @Override
    public Uni<Optional<Supplier>> findById(String id) {
        return findDocument(id).map(document -> Optional.ofNullable(document).map(mapper::toDomain));
    }

    @Override
    public Uni<Boolean> existsByCode(String code) {
        return panacheRepository.count(SupplierQueries.byCode(code)).map(count -> count > 0);
    }

    @Override
    public Uni<Supplier> save(Supplier supplier) {
        Uni<SupplierDocument> saved;
        if (supplier.getId() == null) {
            var document = new SupplierDocument();
            mapper.copyToDocument(supplier, document);
            saved = panacheRepository.persist(document); // l'ObjectId viene generato e assegnato al documento
        } else {
            // Niente dirty checking: il documento va riletto, aggiornato e riscritto
            saved = findDocument(supplier.getId())
                    .onItem().ifNull().failWith(() -> new SupplierNotFoundException(supplier.getId()))
                    .invoke(document -> mapper.copyToDocument(supplier, document))
                    .chain(panacheRepository::update);
        }
        return saved
                .onFailure(SupplierQueries::isDuplicateKey)
                .transform(failure -> new DuplicateSupplierCodeException(supplier.getCode()))
                .map(mapper::toDomain);
    }

    @Override
    public Uni<Boolean> deleteById(String id) {
        return SupplierQueries.toObjectId(id)
                .map(panacheRepository::deleteById)
                .orElseGet(() -> Uni.createFrom().item(false));
    }

    // -------------------------------------------------------------- support

    /** Id non valido: nessuna query, il documento non puo' esistere (item null). */
    private Uni<SupplierDocument> findDocument(String id) {
        Optional<ObjectId> objectId = SupplierQueries.toObjectId(id);
        return objectId.isPresent()
                ? panacheRepository.findById(objectId.get())
                : Uni.createFrom().nullItem();
    }
}
