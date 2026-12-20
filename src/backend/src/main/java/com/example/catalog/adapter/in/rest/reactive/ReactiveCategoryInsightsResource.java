package com.example.catalog.adapter.in.rest.reactive;

import com.example.catalog.adapter.in.rest.mapper.CategoryInsightsRestMapper;
import com.example.catalog.adapter.in.rest.request.GetCategoryInsightsRequest;
import com.example.catalog.adapter.in.rest.response.CategoryInsightsResponse;
import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.application.port.in.reactive.ReactiveCategoryInsightsUseCase;
import io.smallrye.mutiny.Uni;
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
 * Versione reattiva di {@code CategoryInsightsResource}: stesso contratto, ma l'endpoint gira sull'event loop e
 * nessun thread resta in attesa dei due rami paralleli.
 * <p>
 * Niente {@code @Blocking}: metterlo sposterebbe l'intero metodo su un worker thread. Qui basta spostare solo il
 * calcolo CPU, e lo fa l'application service con {@code runSubscriptionOn}.
 */
@Path("/api/v1/reactive/category-insights")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Category insights (reactive)", description = "Statistiche e simulazione con Uni.combine()")
@RequiredArgsConstructor
public class ReactiveCategoryInsightsResource {

    private final ReactiveCategoryInsightsUseCase categoryInsightsUseCase;
    private final CategoryInsightsRestMapper mapper;

    @GET
    @Path("/{category}")
    @Operation(summary = "Insight di una categoria (reattivo)",
            description = "Query reattiva sulle statistiche e, in parallelo, simulazione Monte Carlo su un pool CPU. "
                    + "Risponde quando entrambe sono terminate.")
    @APIResponse(responseCode = "200", description = "Insight calcolati",
            content = @Content(schema = @Schema(implementation = CategoryInsightsResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    @APIResponse(responseCode = "503", description = "Calcolo non terminato entro il timeout",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<CategoryInsightsResponse> getInsights(@Valid @BeanParam GetCategoryInsightsRequest request) {
        return categoryInsightsUseCase.getInsights(mapper.toQuery(request))
                .map(mapper::toResponse);
    }
}
