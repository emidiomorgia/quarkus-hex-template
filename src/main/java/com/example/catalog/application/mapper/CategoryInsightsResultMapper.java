package com.example.catalog.application.mapper;

import com.example.catalog.application.dto.CategoryInsightsResult;
import com.example.catalog.application.port.out.CategoryStatistics;
import com.example.catalog.application.simulation.DemandSimulation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Aggregazione dei due risultati parziali nel DTO di uscita. */
@Mapper
public interface CategoryInsightsResultMapper {

    @Mapping(target = "category", source = "category")
    @Mapping(target = "statistics", source = "statistics")
    @Mapping(target = "demandSimulation", source = "simulation")
    @Mapping(target = "timings", source = "timings")
    CategoryInsightsResult toResult(String category, CategoryStatistics statistics,
                                    DemandSimulation simulation, CategoryInsightsResult.Timings timings);

    CategoryInsightsResult.Statistics toStatistics(CategoryStatistics statistics);

    CategoryInsightsResult.Simulation toSimulation(DemandSimulation simulation);
}
