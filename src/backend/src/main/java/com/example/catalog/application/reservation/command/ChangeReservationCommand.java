package com.example.catalog.application.reservation.command;

import com.example.catalog.application.cqs.Command;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Sostituzione dei campi modificabili (PUT): {@code note} null cancella la nota. */
@Getter
@RequiredArgsConstructor
public class ChangeReservationCommand extends Command<Void> {

    private final UUID id;
    private final int quantity;
    private final String note;
}
