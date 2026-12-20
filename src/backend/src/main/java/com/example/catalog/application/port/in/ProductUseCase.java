package com.example.catalog.application.port.in;

import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.DeleteProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.query.GetProductByIdQuery;
import com.example.catalog.application.query.SearchProductsQuery;

/**
 * Port di ingresso (driving port): interfaccia dell'application service.
 * <p>
 * Livello 1 (no CQS): un'unica interfaccia con letture e scritture.
 * Command e query sono comunque oggetti distinti, cosi' il passaggio
 * al livello 2 consiste solo nello spezzare questa interfaccia.
 */
public interface ProductUseCase {

    PageResult<ProductResult> search(SearchProductsQuery query);

    ProductResult getById(GetProductByIdQuery query);

    ProductResult create(CreateProductCommand command);

    ProductResult replace(ReplaceProductCommand command);

    ProductResult patch(PatchProductCommand command);

    void delete(DeleteProductCommand command);
}
