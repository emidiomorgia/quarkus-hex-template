package com.example.catalog.adapter.in.rest.reservation;

import com.example.catalog.adapter.in.rest.reservation.request.AdjustStockRequest;
import com.example.catalog.adapter.in.rest.reservation.request.ChangeReservationRequest;
import com.example.catalog.adapter.in.rest.reservation.request.PatchReservationRequest;
import com.example.catalog.adapter.in.rest.reservation.request.PlaceReservationRequest;
import com.example.catalog.adapter.in.rest.reservation.request.RegisterStockItemRequest;
import com.example.catalog.adapter.in.rest.reservation.request.SearchReservationsRequest;
import com.example.catalog.adapter.in.rest.reservation.request.SearchStockItemsRequest;
import com.example.catalog.adapter.in.rest.reservation.response.ReservationPageResponse;
import com.example.catalog.adapter.in.rest.reservation.response.ReservationResponse;
import com.example.catalog.adapter.in.rest.reservation.response.StockItemPageResponse;
import com.example.catalog.adapter.in.rest.reservation.response.StockItemResponse;
import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.adapter.in.rest.response.PagedResponse;
import com.example.catalog.application.cqs.CommandBus;
import com.example.catalog.application.cqs.QueryBus;
import com.example.catalog.application.reservation.command.AdjustStockCommand;
import com.example.catalog.application.reservation.command.CancelReservationCommand;
import com.example.catalog.application.reservation.query.GetReservationQuery;
import com.example.catalog.application.reservation.query.GetStockItemQuery;
import io.smallrye.common.annotation.Blocking;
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
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.net.URI;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/**
 * Adapter REST della sezione DDD + CQS: conosce solo i due bus, non gli handler ne' il dominio.
 * <p>
 * I command restituiscono al piu' un id; la rappresentazione nella risposta viene da una query successiva, che
 * legge lo stato confermato.
 * <p>
 * {@code @Blocking}: i metodi restituiscono {@link CompletionStage}, quindi Quarkus li eseguirebbe sull'event
 * loop, dove una transazione JTA non puo' iniziare. Il worker thread si libera subito dopo l'invio al bus.
 */
@Path("/api/v1/ddd")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Stock reservations (DDD + CQS)", description = "Prenotazioni e giacenze: due aggregati, command/query bus")
@Blocking
@RequiredArgsConstructor
public class StockReservationResource {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final ReservationRestMapper mapper;

    // ------------------------------------------------------------ prenotazioni

    @GET
    @Path("/reservations")
    @Operation(summary = "Ricerca prenotazioni")
    @APIResponse(responseCode = "200", description = "Pagina di prenotazioni",
            content = @Content(schema = @Schema(implementation = ReservationPageResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    public CompletionStage<PagedResponse<ReservationResponse>> searchReservations(
            @Valid @BeanParam SearchReservationsRequest request) {
        return queryBus.dispatch(mapper.toQuery(request)).thenApply(mapper::toReservationPage);
    }

    @GET
    @Path("/reservations/{id}")
    @Operation(summary = "Dettaglio prenotazione")
    @APIResponse(responseCode = "200", description = "Prenotazione trovata",
            content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    @APIResponse(responseCode = "404", description = "Prenotazione inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CompletionStage<ReservationResponse> getReservation(@PathParam("id") UUID id) {
        return queryBus.dispatch(new GetReservationQuery(id)).thenApply(mapper::toResponse);
    }

    @POST
    @Path("/reservations")
    @Operation(summary = "Crea prenotazione",
            description = "Salva la prenotazione, impegna la giacenza tramite domain event nella stessa transazione "
                    + "e, dopo il commit, pubblica l'integration event su Kafka.")
    @APIResponse(responseCode = "201", description = "Prenotazione creata; header Location valorizzato",
            content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Nessuna giacenza per lo SKU",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Giacenza modificata da un'altra richiesta: riprovare",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "422", description = "Quota per cliente superata o merce insufficiente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CompletionStage<Response> placeReservation(@Valid @NotNull PlaceReservationRequest request,
                                                      @Context UriInfo uriInfo) {
        // Letto ora: UriInfo e' legato alla richiesta corrente, i passi successivi girano su altri thread
        var location = uriInfo.getAbsolutePathBuilder();
        return commandBus.dispatch(mapper.toCommand(request))
                .thenCompose(this::getReservation)
                .thenApply(body -> created(location.path(body.id().toString()).build(), body));
    }

    @PUT
    @Path("/reservations/{id}")
    @Operation(summary = "Sostituisce quantita' e nota della prenotazione")
    @APIResponse(responseCode = "200", description = "Prenotazione aggiornata",
            content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Prenotazione inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Modifica concorrente: riprovare",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "422", description = "Quota per cliente superata o merce insufficiente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CompletionStage<ReservationResponse> changeReservation(@PathParam("id") UUID id,
                                                                  @Valid @NotNull ChangeReservationRequest request) {
        return commandBus.dispatch(mapper.toCommand(id, request)).thenCompose(done -> getReservation(id));
    }

    @PATCH
    @Path("/reservations/{id}")
    @Operation(summary = "Aggiorna parzialmente una prenotazione",
            description = "Solo i campi presenti e non null vengono modificati.")
    @APIResponse(responseCode = "200", description = "Prenotazione aggiornata",
            content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "Prenotazione inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Modifica concorrente: riprovare",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "422", description = "Quota per cliente superata o merce insufficiente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CompletionStage<ReservationResponse> patchReservation(@PathParam("id") UUID id,
                                                                 @Valid @NotNull PatchReservationRequest request) {
        return commandBus.dispatch(mapper.toCommand(id, request)).thenCompose(done -> getReservation(id));
    }

    @DELETE
    @Path("/reservations/{id}")
    @Operation(summary = "Annulla una prenotazione", description = "Elimina la prenotazione e libera la giacenza.")
    @APIResponse(responseCode = "204", description = "Prenotazione annullata")
    @APIResponse(responseCode = "404", description = "Prenotazione inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Modifica concorrente: riprovare",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CompletionStage<Response> cancelReservation(@PathParam("id") UUID id) {
        return commandBus.dispatch(new CancelReservationCommand(id)).thenApply(done -> Response.noContent().build());
    }

    // ---------------------------------------------------------------- giacenze

    @GET
    @Path("/stock-items")
    @Operation(summary = "Elenco giacenze", description = "Lista paginata in ordine di SKU.")
    @APIResponse(responseCode = "200", description = "Pagina di giacenze",
            content = @Content(schema = @Schema(implementation = StockItemPageResponse.class)))
    @APIResponse(responseCode = "400", description = "Parametri non validi")
    public CompletionStage<PagedResponse<StockItemResponse>> searchStockItems(
            @Valid @BeanParam SearchStockItemsRequest request) {
        return queryBus.dispatch(mapper.toQuery(request)).thenApply(mapper::toStockItemPage);
    }

    @POST
    @Path("/stock-items")
    @Operation(summary = "Registra la giacenza di uno SKU")
    @APIResponse(responseCode = "201", description = "Giacenza registrata",
            content = @Content(schema = @Schema(implementation = StockItemResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "409", description = "SKU gia' registrato",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CompletionStage<Response> registerStockItem(@Valid @NotNull RegisterStockItemRequest request) {
        return commandBus.dispatch(mapper.toCommand(request))
                .thenCompose(done -> getStockItem(request.sku()))
                .thenApply(body -> Response.status(Response.Status.CREATED).entity(body).build());
    }

    @PATCH
    @Path("/stock-items/{sku}")
    @Operation(summary = "Rettifica la giacenza fisica")
    @APIResponse(responseCode = "200", description = "Giacenza aggiornata",
            content = @Content(schema = @Schema(implementation = StockItemResponse.class)))
    @APIResponse(responseCode = "400", description = "Request non valida")
    @APIResponse(responseCode = "404", description = "SKU inesistente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "409", description = "Modifica concorrente: riprovare",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @APIResponse(responseCode = "422", description = "Valore inferiore alla quantita' gia' impegnata",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CompletionStage<StockItemResponse> adjustStock(@PathParam("sku") String sku,
                                                          @Valid @NotNull AdjustStockRequest request) {
        return commandBus.dispatch(new AdjustStockCommand(sku, request.onHand()))
                .thenCompose(done -> getStockItem(sku));
    }

    // ----------------------------------------------------------------- support

    private CompletionStage<StockItemResponse> getStockItem(String sku) {
        return queryBus.dispatch(new GetStockItemQuery(sku)).thenApply(mapper::toResponse);
    }

    private static Response created(URI location, Object body) {
        return Response.created(location).entity(body).build();
    }
}
