package com.example.catalog.adapter.in.rest.reservation.request;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(name = "PatchReservationRequest", description = "Aggiornamento parziale: solo i campi valorizzati cambiano")
public record PatchReservationRequest(

        @Schema(example = "5")
        @Positive
        Integer quantity,

        @Size(max = 500)
        String note) {
}
