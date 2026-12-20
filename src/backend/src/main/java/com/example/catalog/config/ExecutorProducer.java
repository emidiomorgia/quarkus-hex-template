package com.example.catalog.config;

import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.context.ManagedExecutor;

import java.time.Duration;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Executor usati dallo use case Category insights. Il service riceve solo {@link Executor}:
 * la scelta dei pool resta qui, nella configurazione.
 */
public class ExecutorProducer {

    /**
     * Operazioni I/O bound (query): il {@link ManagedExecutor} di Quarkus, cioe' il worker pool gestito
     * (ciclo di vita, metriche e propagazione del contesto a carico del framework).
     */
    @Produces
    @Named("db-executor")
    public Executor dbExecutor(ManagedExecutor managedExecutor) {
        return managedExecutor;
    }

    /**
     * Operazioni CPU bound: pool fisso di platform thread, uno per core. Piu' thread dei core non
     * renderebbero il calcolo piu' veloce; i virtual thread non aiutano perche' il calcolo non si
     * sospende mai su I/O e occuperebbe i carrier thread.
     */
    @Produces
    @Singleton
    @Named("cpu-executor")
    public ExecutorService cpuExecutor() {
        return Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors(), namedThreads("cpu-worker-"));
    }

    public void closeCpuExecutor(@Disposes @Named("cpu-executor") ExecutorService executor) {
        executor.shutdownNow();
    }

    @Produces
    @Named("insights-timeout")
    public Duration insightsTimeout(@ConfigProperty(name = "catalog.insights.timeout") Duration timeout) {
        return timeout;
    }

    private static ThreadFactory namedThreads(String prefix) {
        var counter = new AtomicInteger();
        return runnable -> {
            var thread = new Thread(runnable, prefix + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
