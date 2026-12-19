package com.example.catalog.application.port.in;

import com.example.catalog.application.command.ImportProductCommand;

/**
 * Port di ingresso per gli integration event in arrivo da altri microservizi.
 * <p>
 * L'adapter Kafka traduce il messaggio in {@link ImportProductCommand} e chiama questa port:
 * non conosce repository ne' regole applicative.
 */
public interface ImportProductUseCase {

    /**
     * Crea il prodotto descritto dal command. Idempotente: se lo SKU esiste gia' non fa nulla,
     * cosi' una riconsegna dello stesso messaggio non produce errori ne' duplicati.
     */
    void handle(ImportProductCommand command);
}
