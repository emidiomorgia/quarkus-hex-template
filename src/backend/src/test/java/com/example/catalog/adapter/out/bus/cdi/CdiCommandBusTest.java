package com.example.catalog.adapter.out.bus.cdi;

import com.example.catalog.application.cqs.Command;
import com.example.catalog.application.cqs.CommandBus;
import com.example.catalog.application.cqs.DomainEventCollector;
import com.example.catalog.domain.shared.AggregateRoot;
import com.example.catalog.domain.shared.DomainEvent;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.enterprise.event.ObservesAsync;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionManager;
import jakarta.transaction.TransactionSynchronizationRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Garanzie del bus con il transaction manager reale: handler asincroni su altri thread, ma nella stessa
 * transazione; un solo commit alla fine; rollback se fallisce un handler qualsiasi.
 * Il tag {@code database} serve perche' {@code @QuarkusTest} avvia i Dev Services.
 */
@QuarkusTest
@Tag("database")
class CdiCommandBusTest {

    @Inject
    CommandBus bus;
    @Inject
    Probe probe;
    @Inject
    TransactionManager transactionManager;

    @BeforeEach
    void reset() {
        probe.steps.clear();
        probe.outcomes.clear();
    }

    private <R> R await(Command<R> command) throws Exception {
        return bus.dispatch(command).toCompletableFuture().get(10, TimeUnit.SECONDS);
    }

    @Test
    void command_and_chained_events_share_one_transaction_on_other_threads() throws Exception {
        assertEquals("ok", await(new Start(3, -1)));

        assertEquals(List.of("command", "event-1", "event-2", "event-3"),
                probe.steps.stream().map(Step::name).toList());
        assertEquals(1, probe.steps.stream().map(Step::transaction).distinct().count());
        assertNotNull(probe.steps.getFirst().transaction());
        probe.steps.forEach(step -> assertNotEquals(Thread.currentThread().getName(), step.thread()));
        // Un solo commit, gia' avvenuto quando lo stage si completa
        assertEquals(List.of(Status.STATUS_COMMITTED), probe.outcomes);
        assertNull(transactionManager.getTransaction());
    }

    @Test
    void failure_in_command_handler_rolls_back_and_surfaces_the_original_exception() {
        assertFailure(new Start(1, 0));
        assertEquals(1, probe.steps.size());
    }

    @Test
    void failure_in_a_later_event_handler_rolls_back_everything() {
        assertFailure(new Start(3, 2));
        assertEquals(3, probe.steps.size());
    }

    private void assertFailure(Start command) {
        var failure = assertThrows(ExecutionException.class, () -> await(command));
        assertSame(Boom.class, failure.getCause().getClass());
        assertEquals(List.of(Status.STATUS_ROLLEDBACK), probe.outcomes);
    }

    @Test
    void each_command_has_its_own_transaction() throws Exception {
        await(new Start(0, -1));
        await(new Start(0, -1));

        assertEquals(2, probe.steps.stream().map(Step::transaction).distinct().count());
        assertEquals(List.of(Status.STATUS_COMMITTED, Status.STATUS_COMMITTED), probe.outcomes);
    }

    @Test
    void command_without_handler_fails() {
        var failure = assertThrows(ExecutionException.class, () -> await(new Unhandled()));
        assertInstanceOf(IllegalStateException.class, failure.getCause());
    }

    // ------------------------------------------------------------ messaggi e handler di prova

    static class Boom extends RuntimeException {
    }

    record Step(String name, Object transaction, String thread) {
    }

    /** @see Probe#on(Start) */
    static class Start extends Command<String> {
        final int events;
        final int failAt;

        Start(int events, int failAt) {
            this.events = events;
            this.failAt = failAt;
        }
    }

    static class Unhandled extends Command<Void> {
    }

    record Chained(int index, Start origin, Instant occurredAt) implements DomainEvent {
    }

    static class Source extends AggregateRoot {
        Source(DomainEvent event) {
            registerEvent(event);
        }
    }

    /** {@code @Singleton}: senza client proxy il test legge direttamente i campi. */
    @Singleton
    static class Probe {

        final List<Step> steps = new CopyOnWriteArrayList<>();
        final List<Integer> outcomes = new CopyOnWriteArrayList<>();

        @Inject
        TransactionSynchronizationRegistry registry;
        @Inject
        DomainEventCollector collector;

        void on(@ObservesAsync Start command) {
            registry.registerInterposedSynchronization(new Synchronization() {
                @Override
                public void beforeCompletion() {
                }

                @Override
                public void afterCompletion(int status) {
                    outcomes.add(status);
                }
            });
            step("command", 0, command);
            command.reply("ok");
        }

        void on(@ObservesAsync Chained event) {
            step("event-" + event.index(), event.index(), event.origin());
        }

        private void step(String name, int index, Start origin) {
            steps.add(new Step(name, registry.getTransactionKey(), Thread.currentThread().getName()));
            if (index == origin.failAt) throw new Boom();
            if (index < origin.events) {
                collector.collectFrom(new Source(new Chained(index + 1, origin, Instant.now())));
            }
        }
    }
}
