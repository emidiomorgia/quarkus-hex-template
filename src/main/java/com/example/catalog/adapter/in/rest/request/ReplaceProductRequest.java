package com.example.catalog.adapter.in.rest.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(name = "ReplaceProductRequest", description = "Sostituzione completa (PUT): tutti i campi obbligatori")
public record ReplaceProductRequest(

        @Schema(example = "SKU-0001", required = true)
        @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String sku,

        @Schema(example = "Tastiera meccanica v2", required = true)
        @NotBlank @Size(max = 200)
        String name,

        @Schema(example = "Layout ITA, switch marroni")
        @Size(max = 2000)
        String description,

        @Schema(example = "peripherals", required = true)
        @NotBlank @Size(max = 100)
        String category,

        @Schema(example = "99.90", required = true)
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @Schema(example = "10", required = true)
        @NotNull @PositiveOrZero
        Integer stock,

        @Schema(example = "true", required = true)
        @NotNull
        Boolean active) {
}
