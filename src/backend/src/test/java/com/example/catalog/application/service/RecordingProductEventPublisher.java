package com.example.catalog.application.service;

import com.example.catalog.application.port.out.ProductEventPublisher;
import com.example.catalog.domain.model.Product;

import java.util.ArrayList;
import java.util.List;

/** Fake della port di pubblicazione: registra i prodotti pubblicati, senza Kafka. */
public class RecordingProductEventPublisher implements ProductEventPublisher {

    private final List<Product> created = new ArrayList<>();

    @Override
    public void publishCreated(Product product) {
        created.add(product);
    }

    public List<Product> created() {
        return List.copyOf(created);
    }
}
