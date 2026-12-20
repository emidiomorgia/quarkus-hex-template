package com.example.catalog.adapter.in.rest.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/**
 * Aggiornamento parziale (PATCH). I campi assenti o null non vengono modificati;
 * categories, se presente, sostituisce l'intero elenco.
 */
@Schema(name = "PatchSupplierRequest", description = "Aggiornamento parziale: solo i campi valorizzati vengono modificati")
public record PatchSupplierRequest(

        @Schema(example = "SUP-0001-B")
        @Size(min = 1, max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String code,

        @Schema(example = "Periferiche Spa")
        @Size(min = 1, max = 200)
        String name,

        @Schema(example = "acquisti@periferiche.it")
        @Email @Size(max = 254)
        String email,

        @Schema(example = "FR")
        @Pattern(regexp = "^[A-Za-z]{2}$")
        String country,

        @Size(max = 20)
        List<@NotBlank @Size(max = 100) String> categories,

        @Schema(example = "false")
        Boolean active) {
}
