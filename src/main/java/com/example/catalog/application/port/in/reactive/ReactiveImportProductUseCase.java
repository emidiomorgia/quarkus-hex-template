package com.example.catalog.application.port.in.reactive;

import com.example.catalog.application.command.ImportProductCommand;
import io.smallrye.mutiny.Uni;

/**
 * Versione reattiva di {@link com.example.catalog.application.port.in.ImportProductUseCase}:
 * il Uni si completa quando il prodotto e' salvato (o scartato perche' lo SKU esiste) e l'evento pubblicato.
 */
public interface ReactiveImportProductUseCase {

    Uni<Void> handle(ImportProductCommand command);
}
