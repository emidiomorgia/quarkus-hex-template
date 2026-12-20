package com.example.catalog.adapter.in.rest;

import com.example.catalog.adapter.in.rest.mapper.ProductRestMapper;
import com.example.catalog.adapter.in.rest.request.CreateProductRequest;
import com.example.catalog.adapter.in.rest.request.PatchProductRequest;
import com.example.catalog.adapter.in.rest.request.ReplaceProductRequest;
import com.example.catalog.adapter.in.rest.request.SearchProductsRequest;
import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.adapter.in.rest.response.ProductPageResponse;
import com.example.catalog.adapter.in.rest.response.ProductResponse;
import com.example.catalog.application.dto.ProductResult;
import com.example.catalog.application.port.in.ProductUseCase;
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
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import java.net.URI;

/**
 * Adapter di ingresso REST (driving adapter).
 * <p>
 * Responsabilita': validazione del contratto HTTP, mappatura request -> command/query,
 * invocazione della port di ingresso, mappatura result -> response, status code.
 * Non contiene logica applicativa e non conosce il repository.
 */
@Path("/api/v1/products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Products", description = "Gestione del catalogo prodotti")
@RequiredArgsConstructor
public class ProductResource {

    private final ProductUseCase productUseCase;
    private final ProductRestMapper mapper;

    // ------------------------------------------------------------------ GET /

    @GET
    @Operation(summary = "Ricerca prodotti",
            description = "Lista paginata con filtri opzionali in querystring.")
    @APIResponse(responseCode = "200", description = "Pagina di prodotti",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ProductPageResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    public PagedResponse<ProductResponse> search(@Valid @BeanParam SearchProductsRequest request) {
        var query = mapper.toQuery(request);
        var page = productUseCase.search(query);
        return mapper.toPagedResponse(page);
    }

    // -------------------------------------------------------------- GET /{id}

    @GET
    @Path("/{id}")
    @Operation(summary = "Dettaglio prodotto")
    @APIResponse(responseCode = "200", description = "Prodotto trovato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse getById(
            @Parameter(description = "Id del prodotto", required = true, example = "1")
            @PathParam("id") @Positive Long id) {
        ProductResult result = productUseCase.getById(mapper.toQuery(id));
        return mapper.toResponse(result);
    }

    // ----------------------------------------------------------------- POST /

    @POST
    @Operation(summary = "Crea prodotto")
    @RequestBody(required = true,
            content = @Content(schema = @Schema(implementation = CreateProductRequest.class)))
    @APIResponse(responseCode = "201", description = "Prodotto creato; header Location valorizzato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "409", description = "SKU gia' esistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Response create(@Valid @NotNull CreateProductRequest request, @Context UriInfo uriInfo) {
        ProductResult result = productUseCase.create(mapper.toCommand(request));

        URI location = uriInfo.getAbsolutePathBuilder()
                .path(String.valueOf(result.id()))
                .build();
        return Response.created(location)
                .entity(mapper.toResponse(result))
                .build();
    }

    // ------------------------------------------------------------- PUT /{id}

    @PUT
    @Path("/{id}")
    @Operation(summary = "Sostituisce interamente un prodotto")
    @APIResponse(responseCode = "200", description = "Prodotto aggiornato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "SKU gia' usato da un altro prodotto",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse replace(@PathParam("id") @Positive Long id,
                                   @Valid @NotNull ReplaceProductRequest request) {
        ProductResult result = productUseCase.replace(mapper.toCommand(id, request));
        return mapper.toResponse(result);
    }

    // ----------------------------------------------------------- PATCH /{id}

    @PATCH
    @Path("/{id}")
    @Operation(summary = "Aggiorna parzialmente un prodotto",
            description = "Solo i campi presenti e non null vengono modificati.")
    @APIResponse(responseCode = "200", description = "Prodotto aggiornato",
            content = @Content(schema = @Schema(implementation = ProductResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "SKU gia' usato da un altro prodotto",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse patch(@PathParam("id") @Positive Long id,
                                 @Valid @NotNull PatchProductRequest request) {
        ProductResult result = productUseCase.patch(mapper.toCommand(id, request));
        return mapper.toResponse(result);
    }

    // ---------------------------------------------------------- DELETE /{id}

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Elimina un prodotto")
    @APIResponse(responseCode = "204", description = "Prodotto eliminato")
    @APIResponse(responseCode = "404", description = "Prodotto inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Response delete(@PathParam("id") @Positive Long id) {
        productUseCase.delete(mapper.toDeleteCommand(id));
        return Response.noContent().build();
    }
}
