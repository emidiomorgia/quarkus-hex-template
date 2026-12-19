package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.adapter.out.persistence.jpa.entity.ProductEntity;
import com.example.catalog.adapter.out.persistence.jpa.mapper.ProductEntityMapper;
import com.example.catalog.adapter.out.persistence.jpa.repository.ProductPanacheRepository;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.ProductRepository;
import com.example.catalog.application.port.out.ProductSearchCriteria;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.model.Product;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Adapter di uscita (driven adapter): implementa la port {@link ProductRepository}
 * con Hibernate ORM Panache su PostgreSQL.
 * <p>
 * Flusso di risalita: ProductEntity  ->  ProductEntityMapper  ->  Product  ->  application service.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ProductPersistenceAdapter implements ProductRepository {

    /** Whitelist campo logico -> attributo JPA, evita injection nell'ORDER BY. */
    private static final Map<String, String> SORTABLE_FIELDS = Map.of(
            "name", "name",
            "price", "price",
            "sku", "sku",
            "createdAt", "createdAt");

    private final ProductPanacheRepository panacheRepository;
    private final ProductEntityMapper mapper;

    @Override
    public PageResult<Product> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> params = new HashMap<>();

        if (criteria.name() != null) {
            conditions.add("lower(name) like :name");
            params.put("name", "%" + criteria.name().toLowerCase(Locale.ROOT) + "%");
        }
        if (criteria.category() != null) {
            conditions.add("lower(category) = :category");
            params.put("category", criteria.category().toLowerCase(Locale.ROOT));
        }
        if (criteria.minPrice() != null) {
            conditions.add("price >= :minPrice");
            params.put("minPrice", criteria.minPrice());
        }
        if (criteria.maxPrice() != null) {
            conditions.add("price <= :maxPrice");
            params.put("maxPrice", criteria.maxPrice());
        }
        if (criteria.active() != null) {
            conditions.add("active = :active");
            params.put("active", criteria.active());
        }

        Sort sort = toSort(pageRequest);
        PanacheQuery<ProductEntity> query = conditions.isEmpty()
                ? panacheRepository.findAll(sort)
                : panacheRepository.find(String.join(" and ", conditions), sort, params);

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

    private static Sort toSort(PageRequest pageRequest) {
        String field = SORTABLE_FIELDS.getOrDefault(pageRequest.sortBy(), "id");
        Sort.Direction direction = pageRequest.direction() == SortDirection.DESC
                ? Sort.Direction.Descending
                : Sort.Direction.Ascending;
        // "id" come secondo criterio rende la paginazione deterministica
        return Sort.by(field, direction).and("id", Sort.Direction.Ascending);
    }
}
