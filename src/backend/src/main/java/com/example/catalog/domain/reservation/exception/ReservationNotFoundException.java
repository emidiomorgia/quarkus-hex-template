package com.example.catalog.domain.reservation.exception;

import com.example.catalog.domain.shared.DomainException;

import java.util.UUID;

public class ReservationNotFoundException extends DomainException {

    public ReservationNotFoundException(UUID id) {
        super("RESERVATION_NOT_FOUND", "Reservation " + id + " not found");
    }
}
