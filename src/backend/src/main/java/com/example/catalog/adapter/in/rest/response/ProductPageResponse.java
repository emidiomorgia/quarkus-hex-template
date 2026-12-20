package com.example.catalog.adapter.in.rest.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/**
 * Tipo usato solo per documentare in OpenAPI la risposta paginata di prodotti
 * (le annotazioni non accettano tipi generici).
 */
@Schema(name = "ProductPageResponse")
public record ProductPageResponse(
        List<ProductResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
