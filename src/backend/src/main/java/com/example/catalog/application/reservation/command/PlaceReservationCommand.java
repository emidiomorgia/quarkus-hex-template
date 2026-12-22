package com.example.catalog.application.reservation.command;

import com.example.catalog.application.cqs.Command;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Nuova prenotazione; risponde con l'id assegnato. */
@Getter
@RequiredArgsConstructor
public class PlaceReservationCommand extends Command<UUID> {

    private final String sku;
    private final String customerCode;
    private final int quantity;
    private final String note;
}
