package com.example.catalog.config;

import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Contact;
import org.eclipse.microprofile.openapi.annotations.info.Info;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * Metadati globali OpenAPI. Documento su /q/openapi, UI su /q/swagger-ui.
 */
@OpenAPIDefinition(
        info = @Info(
                title = "Catalog API",
                version = "1.0.0",
                description = "Esempio livello 1: Hexagonal Architecture senza DDD e senza CQS. "
                        + "Prodotti su PostgreSQL, fornitori su MongoDB, insight di categoria calcolati in parallelo.",
                contact = @Contact(name = "Team Catalog", email = "team@example.com")),
        tags = {
                @Tag(name = "Products", description = "Gestione del catalogo prodotti"),
                @Tag(name = "Suppliers", description = "Gestione dei fornitori"),
                @Tag(name = "Category insights", description = "Statistiche e simulazione della domanda per categoria")})
public class CatalogApiApplication extends Application {
}
