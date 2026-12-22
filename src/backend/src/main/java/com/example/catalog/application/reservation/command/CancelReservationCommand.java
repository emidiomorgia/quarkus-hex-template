package com.example.catalog.application.reservation.command;

import com.example.catalog.application.cqs.Command;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Annulla ed elimina la prenotazione, liberando la merce impegnata. */
@Getter
@RequiredArgsConstructor
public class CancelReservationCommand extends Command<Void> {

    private final UUID id;
}
