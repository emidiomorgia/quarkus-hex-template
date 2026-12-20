package com.example.catalog.application.port.out;

/**
 * Port di uscita in sola lettura per le statistiche di categoria.
 * <p>
 * Separata da {@link ProductRepository}: questo use case ha bisogno solo di un aggregato,
 * non dell'intera persistenza dei prodotti (e i fake di test restano piccoli).
 * <p>
 * L'implementazione puo' essere chiamata da un thread diverso da quello della richiesta:
 * non deve dipendere da transazioni o sessioni aperte dal chiamante.
 */
public interface CategoryStatisticsReader {

    CategoryStatistics statisticsFor(String category);
}
