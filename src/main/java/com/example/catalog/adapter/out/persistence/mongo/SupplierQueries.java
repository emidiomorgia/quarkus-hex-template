package com.example.catalog.adapter.out.persistence.mongo;

import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Filtro BSON, ordinamento e conversioni condivisi dall'adapter MongoDB bloccante e da quello reattivo:
 * le due API Panache accettano gli stessi {@link Bson}.
 */
public final class SupplierQueries {

    /** Whitelist campo logico -> campo del documento. */
    private static final Map<String, String> SORTABLE_FIELDS = Map.of(
            "name", "name",
            "code", "code",
            "createdAt", "createdAt");

    private SupplierQueries() {
    }

    /** Un id che non e' un ObjectId valido non puo' esistere: equivale a "non trovato". */
    public static Optional<ObjectId> toObjectId(String id) {
        return id != null && ObjectId.isValid(id) ? Optional.of(new ObjectId(id)) : Optional.empty();
    }

    public static Bson byCode(String code) {
        return Filters.eq("code", code);
    }

    /** Violazione dell'indice unique (E11000). */
    public static boolean isDuplicateKey(Throwable failure) {
        return failure instanceof MongoWriteException e && e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY;
    }

    public static Bson toFilter(SupplierSearchCriteria criteria) {
        List<Bson> filters = new ArrayList<>();
        if (criteria.name() != null) {
            // Pattern.quote: l'input dell'utente non viene interpretato come regex
            filters.add(Filters.regex("name", Pattern.quote(criteria.name()), "i"));
        }
        if (criteria.country() != null) {
            filters.add(Filters.eq("country", criteria.country()));
        }
        if (criteria.category() != null) {
            // su un campo array, eq significa "l'array contiene il valore"
            filters.add(Filters.eq("categories", criteria.category()));
        }
        if (criteria.active() != null) {
            filters.add(Filters.eq("active", criteria.active()));
        }
        return filters.isEmpty() ? Filters.empty() : Filters.and(filters);
    }

    public static Bson toSort(PageRequest pageRequest) {
        String field = pageRequest.sortBy() == null ? "_id" : SORTABLE_FIELDS.getOrDefault(pageRequest.sortBy(), "_id");
        Bson primary = pageRequest.direction() == SortDirection.DESC
                ? Sorts.descending(field)
                : Sorts.ascending(field);
        // _id come secondo criterio rende la paginazione deterministica
        return Sorts.orderBy(primary, Sorts.ascending("_id"));
    }
}
