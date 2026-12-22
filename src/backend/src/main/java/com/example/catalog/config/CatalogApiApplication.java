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
                description = "Hexagonal Architecture: esempi di livello 1 (senza DDD e CQS) e una sezione DDD + CQS. "
                        + "Prodotti su PostgreSQL, fornitori su MongoDB, insight di categoria calcolati in parallelo. "
                        + "Ogni risorsa esiste in versione bloccante (/api/v1/...) e reattiva (/api/v1/reactive/...); "
                        + "prenotazioni e giacenze mostrano DDD + CQS (/api/v1/ddd/...).",
                contact = @Contact(name = "Team Catalog", email = "team@example.com")),
        tags = {
                @Tag(name = "Products", description = "Gestione del catalogo prodotti"),
                @Tag(name = "Suppliers", description = "Gestione dei fornitori"),
                @Tag(name = "Category insights", description = "Statistiche e simulazione della domanda per categoria"),
                @Tag(name = "Products (reactive)", description = "Catalogo prodotti con Hibernate Reactive e Mutiny"),
                @Tag(name = "Suppliers (reactive)", description = "Fornitori con MongoDB Panache reattivo e Mutiny"),
                @Tag(name = "Category insights (reactive)", description = "Statistiche e simulazione con Uni.combine()"),
                @Tag(name = "Stock reservations (DDD + CQS)", description = "Prenotazioni e giacenze: due aggregati, command/query bus")})
public class CatalogApiApplication extends Application {
}
