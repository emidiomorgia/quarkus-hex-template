package com.example.catalog.application.cqs;

import java.util.concurrent.CompletionStage;

/**
 * Invia un command al suo handler, in modo asincrono, dentro una transazione.
 * <p>
 * Lo stage si completa dopo il commit di tutto cio' che il command ha provocato: le scritture dell'handler e
 * quelle degli handler dei domain event. Se uno qualsiasi fallisce, la transazione viene annullata e lo stage
 * termina con l'eccezione originale.
 */
public interface CommandBus {

    <R> CompletionStage<R> dispatch(Command<R> command);
}
