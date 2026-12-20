package com.example.catalog.adapter.in.rest.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

@Schema(name = "CreateSupplierRequest", description = "Dati per la creazione di un fornitore")
public record CreateSupplierRequest(

        @Schema(description = "Codice fornitore univoco", example = "SUP-0001", required = true)
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String code,

        @Schema(description = "Ragione sociale", example = "Periferiche Srl", required = true)
        @NotBlank @Size(max = 200)
        String name,

        @Schema(description = "Email di contatto", example = "ordini@periferiche.it", required = true)
        @NotBlank @Email @Size(max = 254)
        String email,

        @Schema(description = "Paese, codice ISO 3166-1 alpha-2", example = "IT", required = true)
        @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$")
        String country,

        @Schema(description = "Categorie merceologiche fornite", example = "[\"peripherals\", \"audio\"]")
        @Size(max = 20)
        List<@NotBlank @Size(max = 100) String> categories,

        @Schema(description = "Fornitore attivo", example = "true", required = true)
        @NotNull
        Boolean active) {
}
