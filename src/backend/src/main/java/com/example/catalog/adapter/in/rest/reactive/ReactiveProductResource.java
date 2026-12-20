package com.example.catalog.adapter.in.rest.reactive;

import com.example.catalog.adapter.in.rest.mapper.ProductRestMapper;
import com.example.catalog.adapter.in.rest.request.CreateProductRequest;
import com.example.catalog.adapter.in.rest.request.PatchProductRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceProductRequest;
import com.example.catalog.adapter.in.rest.request.SearchProductsRequest;
import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.ProductPageResponse;
import com.example.catalog.adapter.in.rest.response.ProductResponse;
import com.example.catalog.application.port.in.reactive.ReactiveProductUseCase;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestStreamElementType;

/**
 * Adapter di ingresso REST reattivo: stesso contratto HTTP di {@code ProductResource} (request, response,
 * validazione, status code, errori), ma i metodi restituiscono {@link Uni} o {@link Multi}.
 * <p>
 * Un metodo che restituisce Uni/Multi viene eseguito sull'event loop di Vert.x: non deve mai bloccare. Quarkus si
 * sottoscrive al Uni e scrive la risposta quando arriva il valore; un Uni fallito passa dagli stessi
 * {@code RestExceptionMappers} dello stack bloccante. Nessun {@code @Blocking}: sotto c'e' solo codice non bloccante.
 */
@Path("/api/v1/reactive/products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Products (reactive)", description = "Catalogo prodotti con Hibernate Reactive e Mutiny")
@RequiredArgsConstructor
public class ReactiveProductResource {

    private final ReactiveProductUseCase productUseCase;
    private final ProductRestMapper mapper;

    @GET
    @Operation(summary = "Ricerca prodotti (reattiva)", description = "Lista paginata con filtri opzionali in querystring.")
    @APIResponse(responseCode = "200", description = "Pagina di prodotti",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ProductPageResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    public Uni<PagedResponse<ProductResponse>> search(@Valid @BeanParam SearchProductsRequest request) {
        return productUseCase.search(mapper.toQuery(request))
                .map(mapper::toPagedResponse);
    }

    @GET
    @Path("/stream")
    @Produces("application/x-ndjson")
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    @Operation(summary = "Flusso di prodotti (NDJSON)",
            description = "Un prodotto JSON per riga, emessi man mano. Stessi filtri e ordinamento della ricerca; "
                    + "page e size sono ignorati.")
    @APIResponse(responseCode = "200", description = "Flusso di prodotti")
    public Multi<ProductResponse> stream(@Valid @BeanParam SearchProductsRequest request) {
        return productUseCase.stream(mapper.toQuery(request))
                .map(mapper::toResponse);
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Dettaglio prodotto (reattivo)")
    @APIResponse(responseCode = "200", description = "Prodotto trovato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<ProductResponse> getById(
            @Parameter(description = "Id del prodotto", required = true, example = "1")
            @PathParam("id") @Positive Long id) {
        return productUseCase.getById(mapper.toQuery(id))
                .map(mapper::toResponse);
    }

    @POST
    @Operation(summary = "Crea prodotto (reattivo)")
    @RequestBody(required = true, content = @Content(schema = @Schema(implementation = CreateProductRequest.class)))
    @APIResponse(responseCode = "201", description = "Prodotto creato; header Location valorizzato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "409", description = "SKU gia' esistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<Response> create(@Valid @NotNull CreateProductRequest request, @Context UriInfo uriInfo) {
        var location = uriInfo.getAbsolutePathBuilder(); // letto subito, sul thread della richiesta
        return productUseCase.create(mapper.toCommand(request))
                .map(result -> Response.created(location.path(String.valueOf(result.id())).build())
                        .entity(mapper.toResponse(result))
                        .build());
    }

    @PUT
    @Path("/{id}")
    @Operation(summary = "Sostituisce interamente un prodotto (reattivo)")
    @APIResponse(responseCode = "200", description = "Prodotto aggiornato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "SKU gia' usato da un altro prodotto",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<ProductResponse> replace(@PathParam("id") @Positive Long id,
                                        @Valid @NotNull ReplaceProductRequest request) {
        return productUseCase.replace(mapper.toCommand(id, request))
                .map(mapper::toResponse);
    }

    @PATCH
    @Path("/{id}")
    @Operation(summary = "Aggiorna parzialmente un prodotto (reattivo)",
            description = "Solo i campi presenti e non null vengono modificati.")
    @APIResponse(responseCode = "200", description = "Prodotto aggiornato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "SKU gia' usato da un altro prodotto",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<ProductResponse> patch(@PathParam("id") @Positive Long id,
                                      @Valid @NotNull PatchProductRequest request) {
        return productUseCase.patch(mapper.toCommand(id, request))
                .map(mapper::toResponse);
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Elimina un prodotto (reattivo)")
    @APIResponse(responseCode = "204", description = "Prodotto eliminato")
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<Response> delete(@PathParam("id") @Positive Long id) {
        return productUseCase.delete(mapper.toDeleteCommand(id))
                .map(ignored -> Response.noContent().build());
    }
}
