package com.example.catalog.application.service.reactive;

import com.example.catalog.application.port.out.reactive.ReactiveProductEventPublisher;
import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Uni;

import java.util.ArrayList;
import java.util.List;

/** Fake del publisher reattivo: registra i prodotti pubblicati e annota "publish" nel registro eventi condiviso. */
public class RecordingReactiveProductEventPublisher implements ReactiveProductEventPublisher {

    private final List<String> events;
    private final List<Product> created = new ArrayList<>();

    public RecordingReactiveProductEventPublisher(List<String> events) {
        this.events = events;
    }

    @Override
    public Uni<Void> publishCreated(Product product) {
        return Uni.createFrom().item(() -> {
            created.add(product);
            events.add("publish:" + product.getSku());
            return null;
        });
    }

    public List<Product> created() {
        return List.copyOf(created);
    }
}
