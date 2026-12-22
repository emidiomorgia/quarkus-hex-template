package com.example.catalog.adapter.in.rest.reservation.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;

@Getter
@Setter
public class SearchStockItemsRequest {

    @QueryParam("sku")
    @Parameter(description = "Contenuto nello SKU (case-insensitive)", example = "SKU-0001")
    private String sku;

    @QueryParam("page")
    @DefaultValue("0")
    @Min(0) @Max(1_000_000)
    private int page;

    @QueryParam("size")
    @DefaultValue("20")
    @Min(1) @Max(100)
    private int size;
}
