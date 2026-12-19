package com.example.catalog.adapter.out.persistence.jpa;

import com.example.catalog.adapter.out.persistence.jpa.repository.ProductPanacheRepository;
import com.example.catalog.application.port.out.CategoryStatistics;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test dell'adapter: EntityManager e query mock, verifica HQL, parametro e conversione degli aggregati. */
@ExtendWith(MockitoExtension.class)
class CategoryStatisticsPersistenceAdapterUnitTest {

    @Mock
    ProductPanacheRepository panacheRepository;
    @Mock
    EntityManager entityManager;
    @Mock
    TypedQuery<Object[]> query;

    private CategoryStatisticsPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new CategoryStatisticsPersistenceAdapter(panacheRepository);
        when(panacheRepository.getEntityManager()).thenReturn(entityManager);
        when(entityManager.createQuery(CategoryStatisticsPersistenceAdapter.STATISTICS_HQL, Object[].class))
                .thenReturn(query);
        when(query.setParameter("category", "peripherals")).thenReturn(query);
    }

    @Test
    void queries_with_lowercase_category_and_converts_aggregates() {
        // tipi come li restituisce Hibernate: count Long, sum(case) Integer/Long, avg Double, min/max BigDecimal
        when(query.getSingleResult()).thenReturn(new Object[]{
                3L, 2L, 19.966666, new BigDecimal("9.90"), new BigDecimal("30.00"), 17L});

        CategoryStatistics stats = adapter.statisticsFor("Peripherals");

        verify(query).setParameter("category", "peripherals");
        assertEquals(3, stats.productCount());
        assertEquals(2, stats.activeCount());
        assertEquals(new BigDecimal("19.97"), stats.averagePrice());
        assertEquals(new BigDecimal("9.90"), stats.minPrice());
        assertEquals(new BigDecimal("30.00"), stats.maxPrice());
        assertEquals(17, stats.totalStock());
    }

    @Test
    void accepts_integer_sums() {
        when(query.getSingleResult()).thenReturn(new Object[]{
                1L, 1, 5.0, new BigDecimal("5.00"), new BigDecimal("5.00"), 4});

        CategoryStatistics stats = adapter.statisticsFor("peripherals");

        assertEquals(1, stats.activeCount());
        assertEquals(new BigDecimal("5.00"), stats.averagePrice());
        assertEquals(4, stats.totalStock());
    }

    @Test
    void empty_category_returns_empty_statistics() {
        when(query.getSingleResult()).thenReturn(new Object[]{0L, null, null, null, null, null});

        assertEquals(CategoryStatistics.empty(), adapter.statisticsFor("peripherals"));
    }
}
