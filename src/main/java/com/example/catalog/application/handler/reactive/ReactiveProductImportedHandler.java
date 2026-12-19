package com.example.catalog.application.handler.reactive;

import com.example.catalog.application.command.ImportProductCommand;
import com.example.catalog.application.mapper.ProductCommandMapper;
import com.example.catalog.application.port.in.reactive.ReactiveImportProductUseCase;
import com.example.catalog.application.port.out.reactive.ReactiveProductEventPublisher;
import com.example.catalog.application.port.out.reactive.ReactiveProductRepository;
import com.example.catalog.application.port.out.reactive.ReactiveTransactions;
import com.example.catalog.domain.model.Product;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.jboss.logging.Logger;

import java.time.Clock;

/**
 * Versione reattiva di {@link com.example.catalog.application.handler.ProductImportedHandler}:
 * idempotente sullo SKU, salvataggio in transazione, pubblicazione dopo il commit.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class ReactiveProductImportedHandler implements ReactiveImportProductUseCase {

    private static final Logger LOG = Logger.getLogger(ReactiveProductImportedHandler.class);

    private final ReactiveProductRepository productRepository;
    private final ReactiveTransactions transactions;
    private final ProductCommandMapper commandMapper;
    private final ReactiveProductEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    public Uni<Void> handle(ImportProductCommand command) {
        return transactions.inTransaction(() -> productRepository.existsBySku(command.sku())
                        .chain(exists -> exists
                                ? Uni.createFrom().<Product>nullItem() // gia' presente: niente da salvare
                                : productRepository.save(commandMapper.toNewProduct(command, clock.instant()))))
                // fuori dalla transazione: si arriva qui solo dopo il commit
                .onItem().ifNotNull().call(eventPublisher::publishCreated)
                .invoke(saved -> {
                    if (saved == null) {
                        LOG.infof("Prodotto con SKU %s gia' presente, evento %s ignorato",
                                command.sku(), command.sourceEventId());
                    } else {
                        LOG.infof("Prodotto %d (SKU %s) creato dall'evento %s",
                                saved.getId(), saved.getSku(), command.sourceEventId());
                    }
                })
                .replaceWithVoid();
    }
}
