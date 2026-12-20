package com.example.catalog.adapter.in.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Liveness;

/**
 * Liveness: il processo e' vivo e risponde. Esposto su /q/health/live.
 * La readiness verso PostgreSQL e' fornita automaticamente dall'estensione
 * datasource su /q/health/ready.
 */
@Liveness
@ApplicationScoped
public class ApplicationLivenessCheck implements HealthCheck {

    @Override
    public HealthCheckResponse call() {
        return HealthCheckResponse.named("catalog-service")
                .up()
                .withData("architecture", "hexagonal")
                .build();
    }
}
