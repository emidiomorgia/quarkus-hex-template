package com.example.catalog.adapter.in.rest.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;

/**
 * Parametri in querystring per GET /api/v1/suppliers, raccolti con @BeanParam.
 * Esempio: ?name=peri&country=IT&category=audio&active=true&page=0&size=20&sort=name&direction=asc
 */
@Getter
@Setter
public class SearchSuppliersRequest {

    @QueryParam("name")
    @Parameter(description = "Contenuto nel nome (case-insensitive)", example = "peri")
    private String name;

    @QueryParam("country")
    @Pattern(regexp = "^[A-Za-z]{2}$")
    @Parameter(description = "Paese, codice ISO a 2 lettere", example = "IT")
    private String country;

    @QueryParam("category")
    @Parameter(description = "Categoria fornita (match esatto, case-insensitive)", example = "audio")
    private String category;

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
    @Pattern(regexp = "name|code|createdAt")
    @Parameter(description = "Campo di ordinamento: name, code, createdAt", example = "name")
    private String sort;

    @QueryParam("direction")
    @DefaultValue("asc")
    @Pattern(regexp = "(?i)asc|desc")
    @Parameter(description = "Direzione: asc | desc", example = "asc")
    private String direction;
}
