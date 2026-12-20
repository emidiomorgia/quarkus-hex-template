package com.example.catalog.adapter.in.rest.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Aggiornamento parziale (PATCH). I campi assenti o null non vengono modificati.
 * I vincoli si applicano solo ai campi valorizzati.
 */
@Schema(name = "PatchProductRequest", description = "Aggiornamento parziale: solo i campi valorizzati vengono modificati")
public record PatchProductRequest(

        @Schema(example = "SKU-0001-B")
        @Size(min = 1, max = 64) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String sku,

        @Schema(example = "Tastiera meccanica")
        @Size(min = 1, max = 200)
        String name,

        @Size(max = 2000)
        String description,

        @Size(min = 1, max = 100)
        String category,

        @Schema(example = "79.90")
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @Schema(example = "5")
        @PositiveOrZero
        Integer stock,

        @Schema(example = "false")
        Boolean active) {
}
