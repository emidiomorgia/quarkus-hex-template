package com.example.catalog.application.dto;

import java.time.Instant;
import java.util.List;

/** DTO di uscita dell'application service verso gli adapter di ingresso. */
public record SupplierResult(
        String id,
        String code,
        String name,
        String email,
        String country,
        List<String> categories,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {
}
