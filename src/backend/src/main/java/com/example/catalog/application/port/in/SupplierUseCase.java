package com.example.catalog.application.port.in;

import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.DeleteSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.query.GetSupplierByIdQuery;
import com.example.catalog.application.query.SearchSuppliersQuery;

/**
 * Port di ingresso (driving port) per i fornitori.
 * <p>
 * Stessa forma di {@link ProductUseCase}: il fatto che i fornitori stiano su
 * MongoDB e i prodotti su PostgreSQL non e' visibile da qui.
 */
public interface SupplierUseCase {

    PageResult<SupplierResult> search(SearchSuppliersQuery query);

    SupplierResult getById(GetSupplierByIdQuery query);

    SupplierResult create(CreateSupplierCommand command);

    SupplierResult replace(ReplaceSupplierCommand command);

    SupplierResult patch(PatchSupplierCommand command);

    void delete(DeleteSupplierCommand command);
}
