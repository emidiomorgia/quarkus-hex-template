package com.example.catalog.application.reservation.query;

import com.example.catalog.application.cqs.Query;
import com.example.catalog.application.reservation.view.ReservationView;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Dettaglio di una prenotazione. */
@Getter
@RequiredArgsConstructor
public class GetReservationQuery extends Query<ReservationView> {

    private final UUID id;
}
