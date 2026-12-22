package com.example.catalog.application.reservation.command;

import com.example.catalog.application.cqs.Command;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Aggiornamento parziale (PATCH): un campo null significa "non modificare". */
@Getter
@RequiredArgsConstructor
public class PatchReservationCommand extends Command<Void> {

    private final UUID id;
    private final Integer quantity;
    private final String note;
}
