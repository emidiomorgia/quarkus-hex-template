package com.example.catalog.adapter.in.rest.reactive;

import com.example.catalog.adapter.in.rest.mapper.SupplierRestMapper;
import com.example.catalog.adapter.in.rest.request.CreateSupplierRequest;
import com.example.catalog.adapter.in.rest.request.PatchSupplierRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceSupplierRequest;
import com.example.catalog.adapter.in.rest.request.SearchSuppliersRequest;
import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.SupplierPageResponse;
import com.example.catalog.adapter.in.rest.response.SupplierResponse;
import com.example.catalog.application.port.in.reactive.ReactiveSupplierUseCase;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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
 * Adapter di ingresso REST reattivo: stesso contratto HTTP di {@code SupplierResource} (request, response,
 * validazione, status code, errori), ma i metodi restituiscono {@link Uni} o {@link Multi}.
 * <p>
 * Un metodo che restituisce Uni/Multi viene eseguito sull'event loop di Vert.x: non deve mai bloccare. Quarkus si
 * sottoscrive al Uni e scrive la risposta quando arriva il valore; un Uni fallito passa dagli stessi
 * {@code RestExceptionMappers} dello stack bloccante. Nessun {@code @Blocking}: sotto c'e' solo codice non bloccante.
 */
@Path("/api/v1/reactive/suppliers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Suppliers (reactive)", description = "Fornitori con MongoDB Panache reattivo e Mutiny")
@RequiredArgsConstructor
public class ReactiveSupplierResource {

    private final ReactiveSupplierUseCase supplierUseCase;
    private final SupplierRestMapper mapper;

    @GET
    @Operation(summary = "Ricerca fornitori (reattiva)", description = "Lista paginata con filtri opzionali in querystring.")
    @APIResponse(responseCode = "200", description = "Pagina di fornitori",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SupplierPageResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    public Uni<PagedResponse<SupplierResponse>> search(@Valid @BeanParam SearchSuppliersRequest request) {
        return supplierUseCase.search(mapper.toQuery(request))
                .map(mapper::toPagedResponse);
    }

    @GET
    @Path("/stream")
    @Produces("application/x-ndjson")
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    @Operation(summary = "Flusso di fornitori (NDJSON)",
            description = "Un fornitore JSON per riga, letti dal cursore MongoDB, emessi man mano. Stessi filtri e ordinamento della ricerca; "
                    + "page e size sono ignorati.")
    @APIResponse(responseCode = "200", description = "Flusso di fornitori")
    public Multi<SupplierResponse> stream(@Valid @BeanParam SearchSuppliersRequest request) {
        return supplierUseCase.stream(mapper.toQuery(request))
                .map(mapper::toResponse);
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Dettaglio fornitore (reattivo)")
    @APIResponse(responseCode = "200", description = "Fornitore trovato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<SupplierResponse> getById(
            @Parameter(description = "Id del fornitore (ObjectId)", required = true, example = "665f1c2e8a1b2c3d4e5f6789")
            @PathParam("id") String id) {
        return supplierUseCase.getById(mapper.toQuery(id))
                .map(mapper::toResponse);
    }

    @POST
    @Operation(summary = "Crea fornitore (reattivo)")
    @RequestBody(required = true, content = @Content(schema = @Schema(implementation = CreateSupplierRequest.class)))
    @APIResponse(responseCode = "201", description = "Fornitore creato; header Location valorizzato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "409", description = "Codice fornitore gia' esistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<Response> create(@Valid @NotNull CreateSupplierRequest request, @Context UriInfo uriInfo) {
        var location = uriInfo.getAbsolutePathBuilder(); // letto subito, sul thread della richiesta
        return supplierUseCase.create(mapper.toCommand(request))
                .map(result -> Response.created(location.path(result.id()).build())
                        .entity(mapper.toResponse(result))
                        .build());
    }

    @PUT
    @Path("/{id}")
    @Operation(summary = "Sostituisce interamente un fornitore (reattivo)")
    @APIResponse(responseCode = "200", description = "Fornitore aggiornato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Codice gia' usato da un altro fornitore",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<SupplierResponse> replace(@PathParam("id") String id,
                                        @Valid @NotNull ReplaceSupplierRequest request) {
        return supplierUseCase.replace(mapper.toCommand(id, request))
                .map(mapper::toResponse);
    }

    @PATCH
    @Path("/{id}")
    @Operation(summary = "Aggiorna parzialmente un fornitore (reattivo)",
            description = "Solo i campi presenti e non null vengono modificati.")
    @APIResponse(responseCode = "200", description = "Fornitore aggiornato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Codice gia' usato da un altro fornitore",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<SupplierResponse> patch(@PathParam("id") String id,
                                      @Valid @NotNull PatchSupplierRequest request) {
        return supplierUseCase.patch(mapper.toCommand(id, request))
                .map(mapper::toResponse);
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Elimina un fornitore (reattivo)")
    @APIResponse(responseCode = "204", description = "Fornitore eliminato")
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Uni<Response> delete(@PathParam("id") String id) {
        return supplierUseCase.delete(mapper.toDeleteCommand(id))
                .map(ignored -> Response.noContent().build());
    }
}
