package com.example.catalog.adapter.in.rest.mapper;

import com.example.catalog.adapter.in.rest.request.GetCategoryInsightsRequest;
import com.example.catalog.application.dto.CategoryInsightsResult;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CategoryInsightsRestMapperTest {

    private final CategoryInsightsRestMapper mapper = Mappers.getMapper(CategoryInsightsRestMapper.class);

    @Test
    void request_to_query_trims_category() {
        var request = new GetCategoryInsightsRequest();
        request.setCategory("  peripherals ");
        request.setSimulations(5_000);

        var query = mapper.toQuery(request);

        assertEquals("peripherals", query.category());
        assertEquals(5_000, query.simulations());
    }

    @Test
    void result_to_response_copies_all_sections() {
        var result = new CategoryInsightsResult("peripherals",
                new CategoryInsightsResult.Statistics(2, 1, new BigDecimal("15.00"), new BigDecimal("10.00"),
                        new BigDecimal("20.00"), 8),
                new CategoryInsightsResult.Simulation(1_000, new BigDecimal("60.00"), new BigDecimal("12.00"),
                        new BigDecimal("0.0500")),
                new CategoryInsightsResult.Timings(5, 40, 41));

        var response = mapper.toResponse(result);

        assertEquals("peripherals", response.category());
        assertEquals(2, response.statistics().productCount());
        assertEquals(1, response.statistics().activeCount());
        assertEquals(new BigDecimal("15.00"), response.statistics().averagePrice());
        assertEquals(8, response.statistics().totalStock());
        assertEquals(1_000, response.demandSimulation().iterations());
        assertEquals(new BigDecimal("0.0500"), response.demandSimulation().stockoutProbability());
        assertEquals(5, response.timings().statisticsMillis());
        assertEquals(40, response.timings().simulationMillis());
        assertEquals(41, response.timings().totalMillis());
    }

    @Test
    void empty_category_keeps_null_prices() {
        var result = new CategoryInsightsResult("vuota",
                new CategoryInsightsResult.Statistics(0, 0, null, null, null, 0),
                new CategoryInsightsResult.Simulation(1_000, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO),
                new CategoryInsightsResult.Timings(1, 1, 1));

        var response = mapper.toResponse(result);

        assertEquals(0, response.statistics().productCount());
        assertNull(response.statistics().averagePrice());
    }
}
