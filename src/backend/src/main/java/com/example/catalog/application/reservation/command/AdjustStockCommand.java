package com.example.catalog.application.reservation.command;

import com.example.catalog.application.cqs.Command;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Rettifica della giacenza fisica. */
@Getter
@RequiredArgsConstructor
public class AdjustStockCommand extends Command<Void> {

    private final String sku;
    private final int onHand;
}
