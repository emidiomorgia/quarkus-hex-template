package com.example.catalog.adapter.in.rest.reservation.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;

@Getter
@Setter
public class SearchReservationsRequest {

    @QueryParam("sku")
    @Parameter(description = "Contenuto nello SKU (case-insensitive)", example = "SKU-0001")
    private String sku;

    @QueryParam("customerCode")
    @Parameter(description = "Contenuto nel codice cliente (case-insensitive)", example = "CUST-01")
    private String customerCode;

    @QueryParam("page")
    @DefaultValue("0")
    @Min(0) @Max(1_000_000)
    private int page;

    @QueryParam("size")
    @DefaultValue("20")
    @Min(1) @Max(100)
    private int size;

    @QueryParam("sort")
    @DefaultValue("createdAt")
    @Pattern(regexp = "createdAt|sku|customerCode|quantity")
    private String sort;

    @QueryParam("direction")
    @DefaultValue("desc")
    @Pattern(regexp = "(?i)asc|desc")
    private String direction;
}
