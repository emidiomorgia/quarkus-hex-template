package com.example.catalog.adapter.in.rest.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(name = "SupplierResponse", description = "Rappresentazione REST di un fornitore")
public record SupplierResponse(
        @Schema(example = "6763f0c2a1b2c3d4e5f60718") String id,
        @Schema(example = "SUP-0001") String code,
        @Schema(example = "Periferiche Srl") String name,
        @Schema(example = "ordini@periferiche.it") String email,
        @Schema(example = "IT") String country,
        @Schema(example = "[\"peripherals\", \"audio\"]") List<String> categories,
        @Schema(example = "true") boolean active,
        @Schema(example = "2026-12-19T10:15:30Z") Instant createdAt,
        @Schema(example = "2026-12-19T10:15:30Z") Instant updatedAt) {
}
