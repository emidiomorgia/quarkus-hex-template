package com.example.catalog.application.service;

import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.DeleteSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.mapper.SupplierCommandMapper;
import com.example.catalog.application.mapper.SupplierResultMapper;
import com.example.catalog.application.pagination.PageRequest;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.port.in.SupplierUseCase;
import com.example.catalog.application.port.out.SupplierRepository;
import com.example.catalog.application.port.out.SupplierSearchCriteria;
import com.example.catalog.application.query.GetSupplierByIdQuery;
import com.example.catalog.application.query.SearchSuppliersQuery;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.model.Supplier;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.time.Clock;

/**
 * Application service dei fornitori: stessa struttura di {@link ProductApplicationService}.
 * <p>
 * Differenza: niente {@code @Transactional}. Ogni caso d'uso scrive un solo documento
 * MongoDB (operazione atomica); l'unicita' del codice e' garantita anche da un indice
 * unique, quindi una corsa tra due richieste produce comunque un 409.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class SupplierApplicationService implements SupplierUseCase {

    private final SupplierRepository supplierRepository;
    private final SupplierCommandMapper commandMapper;
    private final SupplierResultMapper resultMapper;
    private final Clock clock;

    // ---------------------------------------------------------------- query

    @Override
    public PageResult<SupplierResult> search(SearchSuppliersQuery query) {
        var criteria = new SupplierSearchCriteria(query.name(), query.country(), query.category(), query.active());
        var pageRequest = new PageRequest(query.page(), query.size(), query.sortBy(), query.direction());

        return supplierRepository.search(criteria, pageRequest)
                .map(resultMapper::toResult);
    }

    @Override
    public SupplierResult getById(GetSupplierByIdQuery query) {
        return resultMapper.toResult(load(query.id()));
    }

    // -------------------------------------------------------------- command

    @Override
    public SupplierResult create(CreateSupplierCommand command) {
        if (supplierRepository.existsByCode(command.code())) {
            throw new DuplicateSupplierCodeException(command.code());
        }
        Supplier supplier = commandMapper.toNewSupplier(command, clock.instant());
        return resultMapper.toResult(supplierRepository.save(supplier));
    }

    @Override
    public SupplierResult replace(ReplaceSupplierCommand command) {
        Supplier supplier = load(command.id());
        ensureCodeAvailable(supplier, command.code());

        commandMapper.replace(command, clock.instant(), supplier);

        return resultMapper.toResult(supplierRepository.save(supplier));
    }

    @Override
    public SupplierResult patch(PatchSupplierCommand command) {
        Supplier supplier = load(command.id());

        if (command.code() != null) {
            ensureCodeAvailable(supplier, command.code());
        }
        commandMapper.patch(command, clock.instant(), supplier);

        return resultMapper.toResult(supplierRepository.save(supplier));
    }

    @Override
    public void delete(DeleteSupplierCommand command) {
        if (!supplierRepository.deleteById(command.id())) {
            throw new SupplierNotFoundException(command.id());
        }
    }

    // -------------------------------------------------------------- support

    private Supplier load(String id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new SupplierNotFoundException(id));
    }

    private void ensureCodeAvailable(Supplier current, String requestedCode) {
        if (!current.getCode().equals(requestedCode) && supplierRepository.existsByCode(requestedCode)) {
            throw new DuplicateSupplierCodeException(requestedCode);
        }
    }
}
