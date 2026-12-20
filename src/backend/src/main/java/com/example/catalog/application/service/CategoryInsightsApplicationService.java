package com.example.catalog.application.service;

import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.exception.InsightsTimeoutException;
import com.example.catalog.application.mapper.CategoryInsightsResultMapper;
import com.example.catalog.application.port.in.CategoryInsightsUseCase;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.port.out.CategoryStatisticsReader;
import com.example.catalog.application.query.GetCategoryInsightsQuery;
import com.example.catalog.application.simulation.DemandSimulation;
import com.example.catalog.application.simulation.DemandSimulator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * Application service del terzo use case: fork/join di due operazioni indipendenti.
 * <pre>
 *            ┌─► db-executor  : CategoryStatisticsReader (I/O bound)  ─┐
 *  richiesta ┤                                                          ├─► aggregazione ─► result
 *            └─► cpu-executor : DemandSimulator        (CPU bound)    ─┘
 * </pre>
 * Le due operazioni partono insieme, il thread della richiesta attende entrambe (con timeout) e
 * combina i risultati. Ognuna gira sul pool adatto: I/O sul worker pool gestito da Quarkus, calcolo su
 * un pool di platform thread dimensionato sui core, cosi' un calcolo pesante non toglie thread alle
 * richieste HTTP o alle query.
 * <p>
 * Il service conosce solo {@link Executor} e {@link Duration}: quali pool usare lo decide
 * {@code config/ExecutorProducer}; negli unit test bastano executor del JDK.
 * <p>
 * Nessun {@code @Transactional}: la transazione JTA e' legata al thread e non arriverebbe ai task.
 * Ogni operazione che ne ha bisogno la apre da se' (vedi l'adapter di persistenza).
 * <p>
 * Limite di {@link CompletableFuture}: se un task fallisce o scade il timeout, {@code cancel} sull'altro
 * lo marca come cancellato ma non interrompe il calcolo gia' in corso, che termina a vuoto.
 * La structured concurrency ({@code StructuredTaskScope}) lo interromperebbe, ma in JDK 25 e' ancora preview.
 */
@ApplicationScoped
public class CategoryInsightsApplicationService implements CategoryInsightsUseCase {

    private final CategoryStatisticsReader statisticsReader;
    private final DemandSimulator demandSimulator;
    private final CategoryInsightsResultMapper resultMapper;
    private final Executor dbExecutor;
    private final Executor cpuExecutor;
    private final Duration timeout;

    /** Costruttore esplicito: Lombok non copierebbe i qualificatori {@code @Named} sui parametri. */
    @Inject
    public CategoryInsightsApplicationService(CategoryStatisticsReader statisticsReader,
                                              DemandSimulator demandSimulator,
                                              CategoryInsightsResultMapper resultMapper,
                                              @Named("db-executor") Executor dbExecutor,
                                              @Named("cpu-executor") Executor cpuExecutor,
                                              @Named("insights-timeout") Duration timeout) {
        this.statisticsReader = statisticsReader;
        this.demandSimulator = demandSimulator;
        this.resultMapper = resultMapper;
        this.dbExecutor = dbExecutor;
        this.cpuExecutor = cpuExecutor;
        this.timeout = timeout;
    }

    @Override
    public CategoryInsightsResult getInsights(GetCategoryInsightsQuery query) {
        String category = query.category();
        long start = System.nanoTime();

        // fork: i due task partono subito, ognuno sul proprio executor
        CompletableFuture<Timed<CategoryStatistics>> statistics = CompletableFuture.supplyAsync(
                timed(() -> statisticsReader.statisticsFor(category)), dbExecutor);
        CompletableFuture<Timed<DemandSimulation>> simulation = CompletableFuture.supplyAsync(
                timed(() -> demandSimulator.simulate(category, query.simulations())), cpuExecutor);

        // se uno fallisce non serve aspettare l'altro
        cancelOnFailure(statistics, simulation);
        cancelOnFailure(simulation, statistics);

        try {
            // join: attesa di entrambi (con timeout) e aggregazione
            return statistics
                    .thenCombine(simulation, (stats, sim) -> resultMapper.toResult(
                            category,
                            stats.value(),
                            sim.value(),
                            new CategoryInsightsResult.Timings(stats.millis(), sim.millis(), elapsedMillis(start))))
                    .orTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS)
                    .join();
        } catch (CompletionException e) {
            statistics.cancel(true);
            simulation.cancel(true);
            throw unwrap(e.getCause(), category);
        }
    }

    // -------------------------------------------------------------- support

    private RuntimeException unwrap(Throwable cause, String category) {
        if (cause instanceof TimeoutException) {
            return new InsightsTimeoutException(category, timeout);
        }
        if (cause instanceof RuntimeException runtime) {
            return runtime; // l'eccezione originale del task (es. errore del database)
        }
        if (cause instanceof Error error) {
            throw error;
        }
        return new IllegalStateException("Calcolo degli insight fallito", cause);
    }

    private static void cancelOnFailure(CompletableFuture<?> source, CompletableFuture<?> other) {
        source.whenComplete((ignored, failure) -> {
            if (failure != null) {
                other.cancel(true);
            }
        });
    }

    private static <T> Supplier<Timed<T>> timed(Supplier<T> task) {
        return () -> {
            long start = System.nanoTime();
            T value = task.get();
            return new Timed<>(value, elapsedMillis(start));
        };
    }

    private static long elapsedMillis(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }

    private record Timed<T>(T value, long millis) {
    }
}
