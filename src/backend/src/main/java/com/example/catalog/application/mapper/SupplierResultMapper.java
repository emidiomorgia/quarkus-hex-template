package com.example.catalog.application.mapper;

import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.domain.model.Supplier;
import org.mapstruct.Mapper;

/** Supplier -&gt; SupplierResult (DTO di uscita dell'application layer). */
@Mapper
public interface SupplierResultMapper {

    SupplierResult toResult(Supplier supplier);
}
