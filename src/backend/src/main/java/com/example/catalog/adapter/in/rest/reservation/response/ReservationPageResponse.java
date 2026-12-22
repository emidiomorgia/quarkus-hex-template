package com.example.catalog.adapter.in.rest.reservation.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/** Solo per OpenAPI: le annotazioni non accettano tipi generici. */
@Schema(name = "ReservationPageResponse")
public record ReservationPageResponse(List<ReservationResponse> items, int page, int size, long totalElements,
                                      int totalPages) {
}
