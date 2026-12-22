package com.example.catalog.adapter.in.rest.reservation.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(name = "RegisterStockItemRequest", description = "Giacenza iniziale di uno SKU")
public record RegisterStockItemRequest(

        @Schema(example = "SKU-0001", required = true)
        @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String sku,

        @Schema(example = "Tastiera meccanica", required = true)
        @NotBlank @Size(max = 200)
        String productName,

        @Schema(description = "Giacenza fisica", example = "100", required = true)
        @NotNull @PositiveOrZero
        Integer onHand) {
}
