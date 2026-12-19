package com.example.catalog.application.mapper;

import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.domain.model.Product;
import org.mapstruct.Mapper;

/** Product -&gt; ProductResult (DTO di uscita dell'application layer). */
@Mapper
public interface ProductResultMapper {

    ProductResult toResult(Product product);
}
