package com.example.catalog.adapter.in.rest;

import com.example.catalog.adapter.in.rest.mapper.SupplierRestMapper;
import com.example.catalog.adapter.in.rest.request.CreateSupplierRequest;
import com.example.catalog.adapter.in.rest.request.PatchSupplierRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceSupplierRequest;
import com.example.catalog.adapter.in.rest.request.SearchSuppliersRequest;
import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.SupplierPageResponse;
import com.example.catalog.adapter.in.rest.response.SupplierResponse;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.port.in.SupplierUseCase;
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

import java.net.URI;

/**
 * Adapter di ingresso REST per i fornitori: stessa struttura di {@link ProductResource}.
 * Non sa che dietro la port c'e' MongoDB; l'id e' una stringa opaca
 * (un id inesistente o malformato produce 404).
 */
@Path("/api/v1/suppliers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Suppliers", description = "Gestione dei fornitori")
@RequiredArgsConstructor
public class SupplierResource {

    private final SupplierUseCase supplierUseCase;
    private final SupplierRestMapper mapper;

    // ------------------------------------------------------------------ GET /

    @GET
    @Operation(summary = "Ricerca fornitori",
            description = "Lista paginata con filtri opzionali in querystring.")
    @APIResponse(responseCode = "200", description = "Pagina di fornitori",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SupplierPageResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    public PagedResponse<SupplierResponse> search(@Valid @BeanParam SearchSuppliersRequest request) {
        var page = supplierUseCase.search(mapper.toQuery(request));
        return mapper.toPagedResponse(page);
    }

    // -------------------------------------------------------------- GET /{id}

    @GET
    @Path("/{id}")
    @Operation(summary = "Dettaglio fornitore")
    @APIResponse(responseCode = "200", description = "Fornitore trovato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SupplierResponse getById(
            @Parameter(description = "Id del fornitore", required = true, example = "6763f0c2a1b2c3d4e5f60718")
            @PathParam("id") String id) {
        SupplierResult result = supplierUseCase.getById(mapper.toQuery(id));
        return mapper.toResponse(result);
    }

    // ----------------------------------------------------------------- POST /

    @POST
    @Operation(summary = "Crea fornitore")
    @RequestBody(required = true,
            content = @Content(schema = @Schema(implementation = CreateSupplierRequest.class)))
    @APIResponse(responseCode = "201", description = "Fornitore creato; header Location valorizzato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "409", description = "Codice fornitore gia' esistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Response create(@Valid @NotNull CreateSupplierRequest request, @Context UriInfo uriInfo) {
        SupplierResult result = supplierUseCase.create(mapper.toCommand(request));

        URI location = uriInfo.getAbsolutePathBuilder().path(result.id()).build();
        return Response.created(location)
                .entity(mapper.toResponse(result))
                .build();
    }

    // ------------------------------------------------------------- PUT /{id}

    @PUT
    @Path("/{id}")
    @Operation(summary = "Sostituisce interamente un fornitore")
    @APIResponse(responseCode = "200", description = "Fornitore aggiornato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Codice gia' usato da un altro fornitore",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SupplierResponse replace(@PathParam("id") String id,
                                    @Valid @NotNull ReplaceSupplierRequest request) {
        return mapper.toResponse(supplierUseCase.replace(mapper.toCommand(id, request)));
    }

    // ----------------------------------------------------------- PATCH /{id}

    @PATCH
    @Path("/{id}")
    @Operation(summary = "Aggiorna parzialmente un fornitore",
            description = "Solo i campi presenti e non null vengono modificati; categories sostituisce l'elenco.")
    @APIResponse(responseCode = "200", description = "Fornitore aggiornato",
            content = @Content(schema = @Schema(implementation = SupplierResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Codice gia' usato da un altro fornitore",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SupplierResponse patch(@PathParam("id") String id,
                                  @Valid @NotNull PatchSupplierRequest request) {
        return mapper.toResponse(supplierUseCase.patch(mapper.toCommand(id, request)));
    }

    // ---------------------------------------------------------- DELETE /{id}

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Elimina un fornitore")
    @APIResponse(responseCode = "204", description = "Fornitore eliminato")
    @APIResponse(responseCode = "404", description = "Fornitore inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Response delete(@PathParam("id") String id) {
        supplierUseCase.delete(mapper.toDeleteCommand(id));
        return Response.noContent().build();
    }
}
