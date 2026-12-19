package com.example.catalog.adapter.in.rest.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "ErrorResponse", description = "Errore applicativo")
public record ErrorResponse(
        @Schema(example = "404") int status,
        @Schema(example = "PRODUCT_NOT_FOUND") String code,
        @Schema(example = "Product 42 not found") String message,
        @Schema(example = "/api/v1/products/42") String path,
        Instant timestamp) {
}
