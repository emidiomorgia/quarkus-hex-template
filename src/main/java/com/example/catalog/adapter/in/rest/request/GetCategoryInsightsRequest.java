package com.example.catalog.adapter.in.rest.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;

/** Parametri di GET /api/v1/category-insights/{category}, raccolti con @BeanParam. */
@Getter
@Setter
public class GetCategoryInsightsRequest {

    @PathParam("category")
    @NotBlank
    @Size(max = 100)
    @Parameter(description = "Categoria (case-insensitive)", example = "peripherals")
    private String category;

    @QueryParam("simulations")
    @DefaultValue("1000000")
    @Min(1_000)
    @Max(10_000_000)
    @Parameter(description = "Iterazioni della simulazione Monte Carlo (carico CPU)", example = "1000000")
    private int simulations;
}
