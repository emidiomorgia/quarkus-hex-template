package com.example.catalog.adapter.in.rest.reservation.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(name = "AdjustStockRequest", description = "Rettifica della giacenza fisica")
public record AdjustStockRequest(

        @Schema(description = "Nuova giacenza fisica, non inferiore alla quantita' impegnata", example = "120",
                required = true)
        @NotNull @PositiveOrZero
        Integer onHand) {
}
