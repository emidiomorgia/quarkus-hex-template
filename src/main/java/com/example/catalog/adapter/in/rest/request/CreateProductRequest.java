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

@Schema(name = "CreateProductRequest", description = "Dati per la creazione di un prodotto")
public record CreateProductRequest(

        @Schema(description = "Codice articolo univoco", example = "SKU-0001", required = true)
        @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String sku,

        @Schema(description = "Nome del prodotto", example = "Tastiera meccanica", required = true)
        @NotBlank @Size(max = 200)
        String name,

        @Schema(description = "Descrizione estesa", example = "Layout ITA, switch rossi")
        @Size(max = 2000)
        String description,

        @Schema(description = "Categoria", example = "peripherals", required = true)
        @NotBlank @Size(max = 100)
        String category,

        @Schema(description = "Prezzo unitario", example = "89.90", required = true)
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @Schema(description = "Quantita' disponibile", example = "25", required = true)
        @NotNull @PositiveOrZero
        Integer stock,

        @Schema(description = "Prodotto vendibile", example = "true", required = true)
        @NotNull
        Boolean active) {
}
