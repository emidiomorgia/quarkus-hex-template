package com.example.catalog.adapter.in.rest.reservation.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(name = "PlaceReservationRequest", description = "Dati per la creazione di una prenotazione")
public record PlaceReservationRequest(

        @Schema(description = "SKU con una giacenza registrata", example = "SKU-0001", required = true)
        @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String sku,

        @Schema(description = "Codice cliente", example = "CUST-01", required = true)
        @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String customerCode,

        @Schema(description = "Quantita' da prenotare", example = "10", required = true)
        @NotNull @Positive
        Integer quantity,

        @Schema(description = "Nota libera", example = "Ritiro in sede")
        @Size(max = 500)
        String note) {
}
