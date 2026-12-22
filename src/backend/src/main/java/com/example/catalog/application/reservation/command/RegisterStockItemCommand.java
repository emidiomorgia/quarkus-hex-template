package com.example.catalog.application.reservation.command;

import com.example.catalog.application.cqs.Command;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Registra la giacenza iniziale di uno SKU. */
@Getter
@RequiredArgsConstructor
public class RegisterStockItemCommand extends Command<Void> {

    private final String sku;
    private final String productName;
    private final int onHand;
}
