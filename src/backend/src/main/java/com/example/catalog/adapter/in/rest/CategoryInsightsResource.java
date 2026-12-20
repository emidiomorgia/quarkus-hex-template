package com.example.catalog.adapter.in.rest;

import com.example.catalog.adapter.in.rest.mapper.CategoryInsightsRestMapper;
import com.example.catalog.adapter.in.rest.request.GetCategoryInsightsRequest;
import com.example.catalog.adapter.in.rest.response.CategoryInsightsResponse;
import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.application.port.in.CategoryInsightsUseCase;
import jakarta.validation.Valid;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * Adapter di ingresso REST del terzo use case. Stesse responsabilita' di {@code ProductResource}:
 * validazione, request -> query, port di ingresso, result -> response.
 * <p>
 * Endpoint bloccante: gira su un worker thread, che attende i due task paralleli.
 * La concorrenza e' un dettaglio dell'application service, non del contratto HTTP.
 */
@Path("/api/v1/category-insights")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Category insights", description = "Statistiche e simulazione della domanda per categoria")
@RequiredArgsConstructor
public class CategoryInsightsResource {

    private final CategoryInsightsUseCase categoryInsightsUseCase;
    private final CategoryInsightsRestMapper mapper;

    @GET
    @Path("/{category}")
    @Operation(summary = "Insight di una categoria",
            description = "Legge le statistiche dei prodotti dal database e, in parallelo, esegue una simulazione "
                    + "Monte Carlo della domanda (CPU bound). Risponde quando entrambe sono terminate.")
    @APIResponse(responseCode = "200", description = "Insight calcolati",
            content = @Content(schema = @Schema(implementation = CategoryInsightsResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    @APIResponse(responseCode = "503", description = "Calcolo non terminato entro il timeout",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CategoryInsightsResponse getInsights(@Valid @BeanParam GetCategoryInsightsRequest request) {
        var result = categoryInsightsUseCase.getInsights(mapper.toQuery(request));
        return mapper.toResponse(result);
    }
}
