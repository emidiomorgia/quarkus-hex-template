package com.example.catalog.application.reservation.view;

import java.time.Instant;

public record StockItemView(String sku, String productName, int onHand, int allocated,
                            Instant createdAt, Instant updatedAt) {

    public int available() {
        return onHand - allocated;
    }
}
