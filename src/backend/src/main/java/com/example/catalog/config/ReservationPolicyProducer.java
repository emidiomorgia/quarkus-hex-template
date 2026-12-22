package com.example.catalog.config;

import com.example.catalog.domain.reservation.ReservationPolicy;
import com.example.catalog.domain.reservation.StockItemRepository;
import com.example.catalog.domain.reservation.StockReservationRepository;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.math.BigDecimal;

/** Registra come bean il domain service, che non ha annotazioni di framework. */
public class ReservationPolicyProducer {

    @Produces
    @Singleton
    public ReservationPolicy reservationPolicy(
            StockItemRepository stockItems, StockReservationRepository reservations,
            @ConfigProperty(name = "catalog.reservations.max-customer-share") BigDecimal maxCustomerShare) {
        return new ReservationPolicy(stockItems, reservations, maxCustomerShare);
    }
}
