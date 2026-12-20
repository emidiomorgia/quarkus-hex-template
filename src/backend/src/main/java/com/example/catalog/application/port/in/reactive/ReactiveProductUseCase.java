package com.example.catalog.application.port.in.reactive;

import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.DeleteProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.query.GetProductByIdQuery;
import com.example.catalog.application.query.SearchProductsQuery;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

/**
 * Versione reattiva di {@link com.example.catalog.application.port.in.ProductUseCase}: stessi command,
 * query e result, ma ogni operazione restituisce un {@link Uni} (un solo valore, o un fallimento, in futuro).
 * Niente viene eseguito finche' qualcuno non si sottoscrive (lo fa Quarkus REST restituendo il Uni).
 */
public interface ReactiveProductUseCase {

    Uni<PageResult<ProductResult>> search(SearchProductsQuery query);

    /** Flusso di tutti i prodotti che soddisfano i filtri, nell'ordine richiesto; la paginazione e' ignorata. */
    Multi<ProductResult> stream(SearchProductsQuery query);

    Uni<ProductResult> getById(GetProductByIdQuery query);

    Uni<ProductResult> create(CreateProductCommand command);

    Uni<ProductResult> replace(ReplaceProductCommand command);

    Uni<ProductResult> patch(PatchProductCommand command);

    Uni<Void> delete(DeleteProductCommand command);
}
