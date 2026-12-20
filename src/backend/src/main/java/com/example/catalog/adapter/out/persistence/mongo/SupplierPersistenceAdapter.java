package com.example.catalog.adapter.out.persistence.mongo;

import com.example.catalog.adapter.out.persistence.mongo.document.SupplierDocument;
import com.example.catalog.adapter.out.persistence.mongo.mapper.SupplierDocumentMapper;
import com.example.catalog.adapter.out.persistence.mongo.repository.SupplierPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.port.out.SupplierRepository;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.model.Supplier;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.model.Filters;
import io.quarkus.mongodb.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

/**
 * Adapter di uscita (driven adapter): implementa la port {@link SupplierRepository}
 * con MongoDB Panache.
 * <p>
 * Flusso di risalita: SupplierDocument  ->  SupplierDocumentMapper  ->  Supplier  ->  application service.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class SupplierPersistenceAdapter implements SupplierRepository {

    private final SupplierPanacheRepository panacheRepository;
    private final SupplierDocumentMapper mapper;

    @Override
    public PageResult<Supplier> search(SupplierSearchCriteria criteria, PageRequest pageRequest) {
        PanacheQuery<SupplierDocument> query = panacheRepository.find(toFilter(criteria), toSort(pageRequest));

        List<Supplier> content = query
                .page(Page.of(pageRequest.page(), pageRequest.size()))
                .list()
                .stream()
                .map(mapper::toDomain)
                .toList();

        return new PageResult<>(content, query.count(), pageRequest.page(), pageRequest.size());
    }

    @Override
    public Optional<Supplier> findById(String id) {
        return toObjectId(id)
                .flatMap(panacheRepository::findByIdOptional)
                .map(mapper::toDomain);
    }

    @Override
    public boolean existsByCode(String code) {
        return panacheRepository.count(Filters.eq("code", code)) > 0;
    }

    @Override
    public Supplier save(Supplier supplier) {
        SupplierDocument document;
        try {
            if (supplier.getId() == null) {
                document = new SupplierDocument();
                mapper.copyToDocument(supplier, document);
                panacheRepository.persist(document); // l'ObjectId viene generato e assegnato al documento
            } else {
                // A differenza di JPA non c'e' dirty checking: il documento va riscritto esplicitamente
                document = toObjectId(supplier.getId())
                        .flatMap(panacheRepository::findByIdOptional)
                        .orElseThrow(() -> new SupplierNotFoundException(supplier.getId()));
                mapper.copyToDocument(supplier, document);
                panacheRepository.update(document);
            }
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY) {
                throw new DuplicateSupplierCodeException(supplier.getCode());
            }
            throw e;
        }
        return mapper.toDomain(document);
    }

    @Override
    public boolean deleteById(String id) {
        return toObjectId(id)
                .map(panacheRepository::deleteById)
                .orElse(false);
    }

    // -------------------------------------------------------------- support

    private static Optional<ObjectId> toObjectId(String id) {
        return SupplierQueries.toObjectId(id);
    }

    static Bson toFilter(SupplierSearchCriteria criteria) {
        return SupplierQueries.toFilter(criteria);
    }

    static Bson toSort(PageRequest pageRequest) {
        return SupplierQueries.toSort(pageRequest);
    }
}
