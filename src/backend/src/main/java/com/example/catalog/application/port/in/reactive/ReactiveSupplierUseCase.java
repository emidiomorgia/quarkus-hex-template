package com.example.catalog.application.port.in.reactive;

import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.DeleteSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.query.GetSupplierByIdQuery;
import com.example.catalog.application.query.SearchSuppliersQuery;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

/** Versione reattiva di {@link com.example.catalog.application.port.in.SupplierUseCase}. */
public interface ReactiveSupplierUseCase {

    Uni<PageResult<SupplierResult>> search(SearchSuppliersQuery query);

    /** Flusso di tutti i fornitori che soddisfano i filtri, nell'ordine richiesto; la paginazione e' ignorata. */
    Multi<SupplierResult> stream(SearchSuppliersQuery query);

    Uni<SupplierResult> getById(GetSupplierByIdQuery query);

    Uni<SupplierResult> create(CreateSupplierCommand command);

    Uni<SupplierResult> replace(ReplaceSupplierCommand command);

    Uni<SupplierResult> patch(PatchSupplierCommand command);

    Uni<Void> delete(DeleteSupplierCommand command);
}
