package com.example.catalog.application.service.reactive;

import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.exception.InsightsTimeoutException;
import com.example.catalog.application.mapper.CategoryInsightsResultMapper;
import com.example.catalog.application.port.in.reactive.ReactiveCategoryInsightsUseCase;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.port.out.reactive.ReactiveCategoryStatisticsReader;
import com.example.catalog.application.query.GetCategoryInsightsQuery;
import com.example.catalog.application.simulation.DemandSimulation;
import com.example.catalog.application.simulation.DemandSimulator;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.time.Duration;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Versione reattiva di {@link com.example.catalog.application.service.CategoryInsightsApplicationService}.
 * <pre>
 *            ┌─► ReactiveCategoryStatisticsReader   (I/O non bloccante: nessun thread occupato) ─┐
 *  richiesta ┤                                                                                  ├─► combine ─► result
 *            └─► runSubscriptionOn(cpu-executor) : DemandSimulator  (CPU bound)              ─┘
 * </pre>
 * Differenze rispetto alla versione con {@code CompletableFuture}:
 * <ul>
 *   <li>la query non ha bisogno di un executor: il driver reattivo invia la richiesta e libera il thread,
 *       il risultato arriva sull'event loop;</li>
 *   <li>il calcolo, che bloccherebbe l'event loop, viene spostato sul pool CPU con {@code runSubscriptionOn}:
 *       solo lui, non tutto l'endpoint (cosa che farebbe {@code @Blocking});</li>
 *   <li>niente {@code join()}: nessun thread resta in attesa, la combinazione avviene quando arriva il secondo
 *       risultato. Il timeout e' un operatore della pipeline ({@code ifNoItem().after(...)});</li>
 *   <li>tutto e' lazy: nulla parte finche' Quarkus non si sottoscrive al Uni restituito.</li>
 * </ul>
 * Stesso limite sulla cancellazione: se un ramo fallisce o scade il timeout, Mutiny cancella la sottoscrizione
 * all'altro, ma un calcolo gia' in esecuzione sul pool CPU arriva comunque alla fine.
 */
@ApplicationScoped
public class ReactiveCategoryInsightsApplicationService implements ReactiveCategoryInsightsUseCase {

    private final ReactiveCategoryStatisticsReader statisticsReader;
    private final DemandSimulator demandSimulator;
    private final CategoryInsightsResultMapper resultMapper;
    private final Executor cpuExecutor;
    private final Duration timeout;

    @Inject
    public ReactiveCategoryInsightsApplicationService(ReactiveCategoryStatisticsReader statisticsReader,
                                                      DemandSimulator demandSimulator,
                                                      CategoryInsightsResultMapper resultMapper,
                                                      @Named("cpu-executor") Executor cpuExecutor,
                                                      @Named("insights-timeout") Duration timeout) {
        this.statisticsReader = statisticsReader;
        this.demandSimulator = demandSimulator;
        this.resultMapper = resultMapper;
        this.cpuExecutor = cpuExecutor;
        this.timeout = timeout;
    }

    @Override
    public Uni<CategoryInsightsResult> getInsights(GetCategoryInsightsQuery query) {
        String category = query.category();
        return Uni.createFrom().deferred(() -> {
            long start = System.nanoTime();

            Uni<Timed<CategoryStatistics>> statistics = timed(() -> statisticsReader.statisticsFor(category));
            Uni<Timed<DemandSimulation>> simulation = timed(() -> Uni.createFrom()
                    .item(() -> demandSimulator.simulate(category, query.simulations()))
                    .runSubscriptionOn(cpuExecutor));

            // entrambi i Uni vengono sottoscritti insieme; il primo fallimento fa fallire il risultato
            return Uni.combine().all().unis(statistics, simulation)
                    .with((stats, sim) -> resultMapper.toResult(
                            category,
                            stats.value(),
                            sim.value(),
                            new CategoryInsightsResult.Timings(stats.millis(), sim.millis(), elapsedMillis(start))))
                    .ifNoItem().after(timeout)
                    .failWith(() -> new InsightsTimeoutException(category, timeout));
        });
    }

    // -------------------------------------------------------------- support

    /** Misura dal momento della sottoscrizione (quando l'operazione parte davvero) all'arrivo del risultato. */
    private static <T> Uni<Timed<T>> timed(Supplier<Uni<T>> operation) {
        return Uni.createFrom().deferred(() -> {
            long start = System.nanoTime();
            return operation.get().map(value -> new Timed<>(value, elapsedMillis(start)));
        });
    }

    private static long elapsedMillis(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }

    private record Timed<T>(T value, long millis) {
    }
}
