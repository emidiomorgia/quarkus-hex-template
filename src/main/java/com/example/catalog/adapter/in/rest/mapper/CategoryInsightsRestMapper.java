package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.GetCategoryInsightsRequest;
import com.example.catalog.adapter.in.rest.response.CategoryInsightsResponse;
import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.query.GetCategoryInsightsQuery;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/** Contratto HTTP <-> contratto dell'application layer per lo use case Category insights. */
@Mapper
public interface CategoryInsightsRestMapper {

    @Mapping(target = "category", qualifiedByName = "trim")
    GetCategoryInsightsQuery toQuery(GetCategoryInsightsRequest request);

    CategoryInsightsResponse toResponse(CategoryInsightsResult result);

    @Named("trim")
    default String trim(String value) {
        return value == null ? null : value.trim();
    }
}
