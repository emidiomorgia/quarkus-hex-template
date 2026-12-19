package com.example.catalog.application.service;

import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.exception.InsightsTimeoutException;
import com.example.catalog.application.mapper.CategoryInsightsResultMapper;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.port.out.CategoryStatisticsReader;
import com.example.catalog.application.query.GetCategoryInsightsQuery;
import com.example.catalog.application.simulation.DemandSimulation;
import com.example.catalog.application.simulation.DemandSimulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test dell'application service: executor reali del JDK, reader e simulator finti.
 * Nessun Quarkus, nessun database.
 */
class CategoryInsightsApplicationServiceTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final CategoryStatistics STATS = new CategoryStatistics(
            3, 2, new BigDecimal("20.00"), new BigDecimal("10.00"), new BigDecimal("30.00"), 15);
    private static final DemandSimulation SIMULATION = new DemandSimulation(
            1_000, new BigDecimal("70.12"), new BigDecimal("18.50"), new BigDecimal("0.0600"));

    private ExecutorService dbExecutor;
    private ExecutorService cpuExecutor;

    @BeforeEach
    void setUp() {
        dbExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, "test-db"));
        cpuExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, "test-cpu"));
    }

    @AfterEach
    void tearDown() {
        dbExecutor.shutdownNow();
        cpuExecutor.shutdownNow();
    }

    private CategoryInsightsApplicationService service(CategoryStatisticsReader reader, DemandSimulator simulator,
                                                       Duration timeout) {
        return new CategoryInsightsApplicationService(reader, simulator,
                Mappers.getMapper(CategoryInsightsResultMapper.class), dbExecutor, cpuExecutor, timeout);
    }

    private static GetCategoryInsightsQuery query() {
        return new GetCategoryInsightsQuery("peripherals", 1_000);
    }

    @Test
    void aggregates_statistics_and_simulation() {
        var service = service(category -> STATS, (category, iterations) -> SIMULATION, TIMEOUT);

        CategoryInsightsResult result = service.getInsights(query());

        assertEquals("peripherals", result.category());
        assertEquals(3, result.statistics().productCount());
        assertEquals(2, result.statistics().activeCount());
        assertEquals(new BigDecimal("20.00"), result.statistics().averagePrice());
        assertEquals(15, result.statistics().totalStock());
        assertEquals(1_000, result.demandSimulation().iterations());
        assertEquals(new BigDecimal("70.12"), result.demandSimulation().expectedDailyDemand());
        assertTrue(result.timings().totalMillis() >= 0);
    }

    @Test
    void passes_query_parameters_to_both_operations() {
        var service = service(
                category -> {
                    assertEquals("peripherals", category);
                    return STATS;
                },
                (category, iterations) -> {
                    assertEquals("peripherals", category);
                    assertEquals(1_000, iterations);
                    return SIMULATION;
                },
                TIMEOUT);

        service.getInsights(query());
    }

    @Test
    void runs_the_two_operations_in_parallel_on_their_own_executors() {
        // Ogni task aspetta che anche l'altro sia partito: in sequenza il primo resterebbe bloccato.
        var bothStarted = new CountDownLatch(2);
        var threads = new String[2];
        var service = service(
                category -> {
                    threads[0] = Thread.currentThread().getName();
                    awaitOther(bothStarted);
                    return STATS;
                },
                (category, iterations) -> {
                    threads[1] = Thread.currentThread().getName();
                    awaitOther(bothStarted);
                    return SIMULATION;
                },
                TIMEOUT);

        service.getInsights(query());

        assertEquals("test-db", threads[0]);
        assertEquals("test-cpu", threads[1]);
    }

    @Test
    void total_time_is_close_to_the_slowest_task_not_to_the_sum() {
        var service = service(
                category -> sleepAndReturn(300, STATS),
                (category, iterations) -> sleepAndReturn(300, SIMULATION),
                TIMEOUT);

        var timings = service.getInsights(query()).timings();

        assertTrue(timings.statisticsMillis() >= 300);
        assertTrue(timings.simulationMillis() >= 300);
        assertTrue(timings.totalMillis() < 550, "totale " + timings.totalMillis() + " ms: i task non sono paralleli");
    }

    @Test
    void reader_failure_is_propagated_unchanged() {
        var failure = new IllegalStateException("database non raggiungibile");
        var service = service(category -> { throw failure; }, (category, iterations) -> SIMULATION, TIMEOUT);

        var thrown = assertThrows(IllegalStateException.class, () -> service.getInsights(query()));

        assertSame(failure, thrown);
    }

    @Test
    void simulator_failure_is_propagated_unchanged() {
        var failure = new ArithmeticException("overflow");
        var service = service(category -> STATS, (category, iterations) -> { throw failure; }, TIMEOUT);

        var thrown = assertThrows(ArithmeticException.class, () -> service.getInsights(query()));

        assertSame(failure, thrown);
    }

    @Test
    void slow_operation_raises_timeout() {
        var service = service(category -> STATS,
                (category, iterations) -> sleepAndReturn(2_000, SIMULATION),
                Duration.ofMillis(100));

        var thrown = assertThrows(InsightsTimeoutException.class, () -> service.getInsights(query()));

        assertEquals("peripherals", thrown.getCategory());
        assertEquals(Duration.ofMillis(100), thrown.getTimeout());
        assertNotEquals(-1, thrown.getMessage().indexOf("100 ms"));
    }

    // -------------------------------------------------------------- support

    private static void awaitOther(CountDownLatch latch) {
        latch.countDown();
        try {
            if (!latch.await(2, TimeUnit.SECONDS)) {
                throw new AssertionError("l'altro task non e' partito: esecuzione sequenziale");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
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
