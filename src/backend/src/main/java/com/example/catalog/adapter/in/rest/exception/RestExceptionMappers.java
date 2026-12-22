package com.example.catalog.adapter.in.rest.exception;

import com.example.catalog.adapter.in.rest.response.ErrorResponse;
import com.example.catalog.application.exception.InsightsTimeoutException;
import com.example.catalog.domain.exception.DuplicateSkuException;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.ProductNotFoundException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import com.example.catalog.domain.reservation.exception.DuplicateStockItemException;
import com.example.catalog.domain.reservation.exception.ReservationNotFoundException;
import com.example.catalog.domain.reservation.exception.StockItemNotFoundException;
import com.example.catalog.domain.shared.ConcurrentUpdateException;
import com.example.catalog.domain.shared.DomainException;
import com.example.catalog.domain.shared.DomainRuleViolationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.time.Instant;

/**
 * Traduzione delle eccezioni applicative in risposte HTTP.
 * <p>
 * Gli errori di Bean Validation (400) sono gestiti dal mapper standard
 * dell'estensione quarkus-hibernate-validator.
 */
public class RestExceptionMappers {

    private static final int UNPROCESSABLE_CONTENT = 422;

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> mapNotFound(ProductNotFoundException e, UriInfo uriInfo) {
        return error(Response.Status.NOT_FOUND, "PRODUCT_NOT_FOUND", e.getMessage(), uriInfo);
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> mapDuplicateSku(DuplicateSkuException e, UriInfo uriInfo) {
        return error(Response.Status.CONFLICT, "DUPLICATE_SKU", e.getMessage(), uriInfo);
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> mapSupplierNotFound(SupplierNotFoundException e, UriInfo uriInfo) {
        return error(Response.Status.NOT_FOUND, "SUPPLIER_NOT_FOUND", e.getMessage(), uriInfo);
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> mapDuplicateSupplierCode(DuplicateSupplierCodeException e, UriInfo uriInfo) {
        return error(Response.Status.CONFLICT, "DUPLICATE_SUPPLIER_CODE", e.getMessage(), uriInfo);
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> mapInsightsTimeout(InsightsTimeoutException e, UriInfo uriInfo) {
        return error(Response.Status.SERVICE_UNAVAILABLE, "INSIGHTS_TIMEOUT", e.getMessage(), uriInfo);
    }

    // ------------------------------------------------------------- DDD + CQS

    @ServerExceptionMapper({ReservationNotFoundException.class, StockItemNotFoundException.class})
    public RestResponse<ErrorResponse> mapReservationNotFound(DomainException e, UriInfo uriInfo) {
        return error(Response.Status.NOT_FOUND.getStatusCode(), e.getCode(), e.getMessage(), uriInfo);
    }

    @ServerExceptionMapper({DuplicateStockItemException.class, ConcurrentUpdateException.class})
    public RestResponse<ErrorResponse> mapReservationConflict(DomainException e, UriInfo uriInfo) {
        return error(Response.Status.CONFLICT.getStatusCode(), e.getCode(), e.getMessage(), uriInfo);
    }

    /** Request corretta ma contraria a una regola di dominio. */
    @ServerExceptionMapper
    public RestResponse<ErrorResponse> mapRuleViolation(DomainRuleViolationException e, UriInfo uriInfo) {
        return error(UNPROCESSABLE_CONTENT, e.getCode(), e.getMessage(), uriInfo);
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> mapIllegalArgument(IllegalArgumentException e, UriInfo uriInfo) {
        return error(Response.Status.BAD_REQUEST, "INVALID_ARGUMENT", e.getMessage(), uriInfo);
    }

    private static RestResponse<ErrorResponse> error(Response.Status status, String code,
                                                     String message, UriInfo uriInfo) {
        return error(status.getStatusCode(), code, message, uriInfo);
    }

    private static RestResponse<ErrorResponse> error(int status, String code, String message, UriInfo uriInfo) {
        var body = new ErrorResponse(
                status, code, message, "/" + uriInfo.getPath().replaceFirst("^/", ""), Instant.now());
        return RestResponse.ResponseBuilder.<ErrorResponse>create(status, null).entity(body).build();
    }
}
