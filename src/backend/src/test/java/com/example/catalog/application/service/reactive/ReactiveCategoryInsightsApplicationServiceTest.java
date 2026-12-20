package com.example.catalog.application.service.reactive;

import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.exception.InsightsTimeoutException;
import com.example.catalog.application.mapper.CategoryInsightsResultMapper;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.port.out.reactive.ReactiveCategoryStatisticsReader;
import com.example.catalog.application.query.GetCategoryInsightsQuery;
import com.example.catalog.application.simulation.DemandSimulation;
import com.example.catalog.application.simulation.DemandSimulator;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test del service reattivo: reader reattivo finto, simulator finto, executor CPU reale del JDK.
 * Nessun Quarkus, nessun database, nessun event loop.
 */
class ReactiveCategoryInsightsApplicationServiceTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final CategoryStatistics STATS = new CategoryStatistics(
            3, 2, new BigDecimal("20.00"), new BigDecimal("10.00"), new BigDecimal("30.00"), 15);
    private static final DemandSimulation SIMULATION = new DemandSimulation(
            1_000, new BigDecimal("70.12"), new BigDecimal("18.50"), new BigDecimal("0.0600"));

    private ExecutorService cpuExecutor;

    @BeforeEach
    void setUp() {
        cpuExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, "test-cpu"));
    }

    @AfterEach
    void tearDown() {
        cpuExecutor.shutdownNow();
    }

    private ReactiveCategoryInsightsApplicationService service(ReactiveCategoryStatisticsReader reader,
                                                               DemandSimulator simulator, Duration timeout) {
        return new ReactiveCategoryInsightsApplicationService(reader, simulator,
                Mappers.getMapper(CategoryInsightsResultMapper.class), cpuExecutor, timeout);
    }

    private static GetCategoryInsightsQuery query() {
        return new GetCategoryInsightsQuery("peripherals", 1_000);
    }

    private static <T> T await(Uni<T> uni) {
        return uni.await().atMost(Duration.ofSeconds(10));
    }

    @Test
    void aggregates_statistics_and_simulation() {
        var service = service(category -> Uni.createFrom().item(STATS), (category, iterations) -> SIMULATION, TIMEOUT);

        CategoryInsightsResult result = await(service.getInsights(query()));

        assertEquals("peripherals", result.category());
        assertEquals(3, result.statistics().productCount());
        assertEquals(new BigDecimal("20.00"), result.statistics().averagePrice());
        assertEquals(1_000, result.demandSimulation().iterations());
        assertTrue(result.timings().totalMillis() >= 0);
    }

    @Test
    void is_lazy_until_subscription() {
        var calls = new AtomicInteger();
        var service = service(category -> {
            calls.incrementAndGet();
            return Uni.createFrom().item(STATS);
        }, (category, iterations) -> SIMULATION, TIMEOUT);

        Uni<CategoryInsightsResult> pending = service.getInsights(query());
        assertEquals(0, calls.get());

        await(pending);
        assertEquals(1, calls.get());
    }

    @Test
    void simulation_runs_on_the_cpu_executor() {
        var thread = new AtomicReference<String>();
        var service = service(category -> Uni.createFrom().item(STATS), (category, iterations) -> {
            thread.set(Thread.currentThread().getName());
            return SIMULATION;
        }, TIMEOUT);

        await(service.getInsights(query()));

        assertEquals("test-cpu", thread.get());
    }

    @Test
    void both_branches_run_in_parallel() {
        // Il reader completa solo quando la simulazione e' gia' partita: in sequenza (reader prima) andrebbe in timeout.
        var simulationStarted = new CompletableFuture<Void>();
        var service = service(
                category -> Uni.createFrom().completionStage(simulationStarted).replaceWith(STATS),
                (category, iterations) -> {
                    simulationStarted.complete(null);
                    return SIMULATION;
                },
                Duration.ofSeconds(2));

        assertEquals(3, await(service.getInsights(query())).statistics().productCount());
    }

    @Test
    void total_time_is_close_to_the_slowest_branch_not_to_the_sum() {
        var service = service(
                category -> Uni.createFrom().item(STATS).onItem().delayIt().by(Duration.ofMillis(300)),
                (category, iterations) -> sleepAndReturn(300, SIMULATION),
                TIMEOUT);

        var timings = await(service.getInsights(query())).timings();

        assertTrue(timings.statisticsMillis() >= 300);
        assertTrue(timings.simulationMillis() >= 300);
        assertTrue(timings.totalMillis() < 550, "totale " + timings.totalMillis() + " ms: i rami non sono paralleli");
    }

    @Test
    void reader_failure_is_propagated_unchanged() {
        var failure = new IllegalStateException("database non raggiungibile");
        var service = service(category -> Uni.createFrom().failure(failure), (category, iterations) -> SIMULATION, TIMEOUT);

        var thrown = assertThrows(IllegalStateException.class, () -> await(service.getInsights(query())));

        assertSame(failure, thrown);
    }

    @Test
    void simulator_failure_is_propagated_unchanged() {
        var failure = new ArithmeticException("overflow");
        var service = service(category -> Uni.createFrom().item(STATS), (category, iterations) -> { throw failure; },
                TIMEOUT);

        var thrown = assertThrows(ArithmeticException.class, () -> await(service.getInsights(query())));

        assertSame(failure, thrown);
    }

    @Test
    void slow_branch_raises_timeout() {
        var service = service(category -> Uni.createFrom().item(STATS),
                (category, iterations) -> sleepAndReturn(2_000, SIMULATION),
                Duration.ofMillis(100));

        var thrown = assertThrows(InsightsTimeoutException.class, () -> await(service.getInsights(query())));

        assertEquals("peripherals", thrown.getCategory());
        assertEquals(Duration.ofMillis(100), thrown.getTimeout());
    }

    private static <T> T sleepAndReturn(long millis, T value) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return value;
    }
}
