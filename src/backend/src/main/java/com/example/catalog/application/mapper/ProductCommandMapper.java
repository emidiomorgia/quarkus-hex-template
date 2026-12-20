package com.example.catalog.application.mapper;

import com.example.catalog.application.command.CreateProductCommand;
import com.example.catalog.application.command.ImportProductCommand;
import com.example.catalog.application.command.PatchProductCommand;
import com.example.catalog.application.command.ReplaceProductCommand;
import com.example.catalog.domain.model.Product;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.time.Instant;

/**
 * Applicazione dei command al modello Product.
 * <p>
 * Le regole applicative (unicita' SKU, esistenza del prodotto) restano
 * nell'application service: qui c'e' solo la copia dei campi.
 */
@Mapper
public interface ProductCommandMapper {

    /** Nuovo prodotto non ancora persistito: id null, createdAt = updatedAt = now. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    Product toNewProduct(CreateProductCommand command, Instant now);

    /** Prodotto importato da un altro microservizio: stesse regole della creazione via API. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    Product toNewProduct(ImportProductCommand command, Instant now);

    /** PUT: sovrascrive tutti i campi modificabili. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", source = "now")
    void replace(ReplaceProductCommand command, Instant now, @MappingTarget Product product);

    /** PATCH: i campi null del command non modificano il prodotto. */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", source = "now")
    void patch(PatchProductCommand command, Instant now, @MappingTarget Product product);
}
