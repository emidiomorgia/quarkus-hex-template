package com.example.catalog.application.simulation;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonteCarloDemandSimulatorTest {

    private final MonteCarloDemandSimulator simulator = new MonteCarloDemandSimulator();

    @Test
    void same_input_gives_same_result() {
        assertEquals(simulator.simulate("peripherals", 50_000), simulator.simulate("peripherals", 50_000));
    }

    @Test
    void category_is_case_insensitive() {
        assertEquals(simulator.simulate("Peripherals", 10_000), simulator.simulate("peripherals", 10_000));
    }

    @Test
    void different_categories_give_different_results() {
        assertNotEquals(simulator.simulate("peripherals", 10_000).expectedDailyDemand(),
                simulator.simulate("displays", 10_000).expectedDailyDemand());
    }

    @Test
    void results_are_in_the_expected_range() {
        DemandSimulation result = simulator.simulate("peripherals", 200_000);

        assertEquals(200_000, result.iterations());
        // base tra 50 e 99, media lognormale corretta e stagionalita' a media ~1
        assertTrue(result.expectedDailyDemand().compareTo(new BigDecimal("45")) > 0);
        assertTrue(result.expectedDailyDemand().compareTo(new BigDecimal("110")) < 0);
        assertTrue(result.standardDeviation().signum() > 0);
        assertTrue(result.stockoutProbability().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(result.stockoutProbability().compareTo(new BigDecimal("0.2")) < 0);
        assertEquals(2, result.expectedDailyDemand().scale());
        assertEquals(4, result.stockoutProbability().scale());
    }

    @Test
    void rejects_non_positive_iterations() {
        assertThrows(IllegalArgumentException.class, () -> simulator.simulate("peripherals", 0));
    }
}
