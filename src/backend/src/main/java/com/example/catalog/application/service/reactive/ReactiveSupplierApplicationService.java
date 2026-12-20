package com.example.catalog.application.service.reactive;

import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.DeleteSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.mapper.SupplierCommandMapper;
import com.example.catalog.application.mapper.SupplierResultMapper;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.port.in.reactive.ReactiveSupplierUseCase;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.application.port.out.reactive.ReactiveSupplierRepository;
import com.example.catalog.application.query.GetSupplierByIdQuery;
import com.example.catalog.application.query.SearchSuppliersQuery;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.model.Supplier;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.time.Clock;

/**
 * Versione reattiva di {@link com.example.catalog.application.service.SupplierApplicationService}.
 * Come nello stack bloccante niente transazioni: ogni caso d'uso scrive un solo documento MongoDB.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReactiveSupplierApplicationService implements ReactiveSupplierUseCase {

    private final ReactiveSupplierRepository supplierRepository;
    private final SupplierCommandMapper commandMapper;
    private final SupplierResultMapper resultMapper;
    private final Clock clock;

    // ---------------------------------------------------------------- query

    @Override
    public Uni<PageResult<SupplierResult>> search(SearchSuppliersQuery query) {
        var pageRequest = new PageRequest(query.page(), query.size(), query.sortBy(), query.direction());
        return supplierRepository.search(criteria(query), pageRequest)
                .map(page -> page.map(resultMapper::toResult));
    }

    @Override
    public Multi<SupplierResult> stream(SearchSuppliersQuery query) {
        return supplierRepository.stream(criteria(query), query.sortBy(), query.direction())
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<SupplierResult> getById(GetSupplierByIdQuery query) {
        return load(query.id()).map(resultMapper::toResult);
    }

    // -------------------------------------------------------------- command

    @Override
    public Uni<SupplierResult> create(CreateSupplierCommand command) {
        return supplierRepository.existsByCode(command.code())
                .chain(exists -> {
                    if (exists) {
                        throw new DuplicateSupplierCodeException(command.code());
                    }
                    return supplierRepository.save(commandMapper.toNewSupplier(command, clock.instant()));
                })
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<SupplierResult> replace(ReplaceSupplierCommand command) {
        return load(command.id())
                .call(supplier -> ensureCodeAvailable(supplier, command.code()))
                .invoke(supplier -> commandMapper.replace(command, clock.instant(), supplier))
                .chain(supplierRepository::save)
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<SupplierResult> patch(PatchSupplierCommand command) {
        return load(command.id())
                .call(supplier -> command.code() == null
                        ? Uni.createFrom().voidItem()
                        : ensureCodeAvailable(supplier, command.code()))
                .invoke(supplier -> commandMapper.patch(command, clock.instant(), supplier))
                .chain(supplierRepository::save)
                .map(resultMapper::toResult);
    }

    @Override
    public Uni<Void> delete(DeleteSupplierCommand command) {
        return supplierRepository.deleteById(command.id())
                .invoke(deleted -> {
                    if (!deleted) {
                        throw new SupplierNotFoundException(command.id());
                    }
                })
                .replaceWithVoid();
    }

    // -------------------------------------------------------------- support

    private static SupplierSearchCriteria criteria(SearchSuppliersQuery query) {
        return new SupplierSearchCriteria(query.name(), query.country(), query.category(), query.active());
    }

    private Uni<Supplier> load(String id) {
        return supplierRepository.findById(id)
                .map(found -> found.orElseThrow(() -> new SupplierNotFoundException(id)));
    }

    private Uni<Void> ensureCodeAvailable(Supplier current, String requestedCode) {
        if (current.getCode().equals(requestedCode)) {
            return Uni.createFrom().voidItem();
        }
        return supplierRepository.existsByCode(requestedCode)
                .invoke(exists -> {
                    if (exists) {
                        throw new DuplicateSupplierCodeException(requestedCode);
                    }
                })
                .replaceWithVoid();
    }
}
