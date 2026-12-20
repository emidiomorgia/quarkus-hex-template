package com.example.catalog.adapter.in.rest.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;

import java.math.BigDecimal;

/**
 * Parametri in querystring per GET /api/v1/products, raccolti con @BeanParam.
 * Esempio: ?name=tast&category=peripherals&minPrice=10&maxPrice=100&active=true&page=0&size=20&sort=price&direction=desc
 */
@Getter
@Setter
public class SearchProductsRequest {

    @QueryParam("name")
    @Parameter(description = "Contenuto nel nome (case-insensitive)", example = "tast")
    private String name;

    @QueryParam("category")
    @Parameter(description = "Categoria (match esatto, case-insensitive)", example = "peripherals")
    private String category;

    @QueryParam("minPrice")
    @DecimalMin("0.00")
    @Parameter(description = "Prezzo minimo incluso", example = "10.00")
    private BigDecimal minPrice;

    @QueryParam("maxPrice")
    @DecimalMin("0.00")
    @Parameter(description = "Prezzo massimo incluso", example = "100.00")
    private BigDecimal maxPrice;

    @QueryParam("active")
    @Parameter(description = "Filtra per stato attivo", example = "true")
    private Boolean active;

    @QueryParam("page")
    @DefaultValue("0")
    @Min(0)
    @Parameter(description = "Indice pagina, 0-based", example = "0")
    private int page;

    @QueryParam("size")
    @DefaultValue("20")
    @Min(1) @Max(100)
    @Parameter(description = "Elementi per pagina (1-100)", example = "20")
    private int size;

    @QueryParam("sort")
    @DefaultValue("name")
    @Pattern(regexp = "name|price|sku|createdAt")
    @Parameter(description = "Campo di ordinamento: name, price, sku, createdAt", example = "price")
    private String sort;

    @QueryParam("direction")
    @DefaultValue("asc")
    @Pattern(regexp = "(?i)asc|desc")
    @Parameter(description = "Direzione: asc | desc", example = "desc")
    private String direction;
}
