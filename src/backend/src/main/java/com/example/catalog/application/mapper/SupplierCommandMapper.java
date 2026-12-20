package com.example.catalog.application.mapper;

import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.domain.model.Supplier;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.time.Instant;

/**
 * Applicazione dei command al modello Supplier. Solo copia dei campi: le regole
 * (unicita' del codice, esistenza) restano nell'application service.
 */
@Mapper
public interface SupplierCommandMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    Supplier toNewSupplier(CreateSupplierCommand command, Instant now);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", source = "now")
    void replace(ReplaceSupplierCommand command, Instant now, @MappingTarget Supplier supplier);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", source = "now")
    void patch(PatchSupplierCommand command, Instant now, @MappingTarget Supplier supplier);
}
