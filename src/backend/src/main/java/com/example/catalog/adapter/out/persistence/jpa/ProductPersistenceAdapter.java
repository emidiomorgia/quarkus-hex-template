package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.adapter.out.persistence.jpa.mapper.ProductEntityMapper;
import com.example.catalog.adapter.out.persistence.jpa.repository.ProductPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.port.out.ProductRepository;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

/**
 * Adapter di uscita (driven adapter): implementa la port {@link ProductRepository}
 * con Hibernate ORM Panache su PostgreSQL.
 * <p>
 * Flusso di risalita: ProductEntity  ->  ProductEntityMapper  ->  Product  ->  application service.
 * Filtro e ordinamento della ricerca sono in {@link ProductQueries}, condivisi con l'adapter reattivo.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ProductPersistenceAdapter implements ProductRepository {

    private final ProductPanacheRepository panacheRepository;
    private final ProductEntityMapper mapper;

    @Override
    public PageResult<Product> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
        ProductQueries.Where where = ProductQueries.where(criteria);
        Sort sort = ProductQueries.sort(pageRequest);
        PanacheQuery<ProductEntity> query = where.isEmpty()
                ? panacheRepository.findAll(sort)
                : panacheRepository.find(where.hql(), sort, where.params());

        List<Product> content = query
                .page(Page.of(pageRequest.page(), pageRequest.size()))
                .list()
                .stream()
                .map(mapper::toDomain)
                .toList();

        return new PageResult<>(content, query.count(), pageRequest.page(), pageRequest.size());
    }

    @Override
    public Optional<Product> findById(Long id) {
        return panacheRepository.findByIdOptional(id)
                .map(mapper::toDomain);
    }

    @Override
    public boolean existsBySku(String sku) {
        return panacheRepository.count("sku", sku) > 0;
    }

    @Override
    public Product save(Product product) {
        ProductEntity entity;
        if (product.getId() == null) {
            entity = new ProductEntity();
            mapper.copyToEntity(product, entity);
            panacheRepository.persist(entity);
        } else {
            // Entity managed: le modifiche vengono scritte al commit della transazione
            entity = panacheRepository.findByIdOptional(product.getId())
                    .orElseThrow(() -> new ProductNotFoundException(product.getId()));
            mapper.copyToEntity(product, entity);
        }
        panacheRepository.flush();
        return mapper.toDomain(entity);
    }

    @Override
    public boolean deleteById(Long id) {
        return panacheRepository.deleteById(id);
    }

}
