package com.example.catalog.adapter.in.messaging.kafka.reactive;

import com.example.catalog.adapter.in.messaging.kafka.mapper.ProductMessageMapper;
import com.example.catalog.adapter.in.messaging.kafka.message.ProductImportedMessage;
import com.example.catalog.application.command.ImportProductCommand;
import com.example.catalog.application.port.in.reactive.ReactiveImportProductUseCase;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit test del consumer reattivo: gli errori non vengono lanciati ma restituiti come Uni fallito
 * (SmallRye ne fa il nack e il messaggio va in DLQ).
 */
@ExtendWith(MockitoExtension.class)
class ReactiveProductImportedConsumerUnitTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock
    ReactiveImportProductUseCase useCase;

    private ReactiveProductImportedConsumer consumer;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator())
                .buildValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @BeforeEach
    void setUp() {
        consumer = new ReactiveProductImportedConsumer(useCase, Mappers.getMapper(ProductMessageMapper.class), validator);
    }

    private static ProductImportedMessage message(String eventType, String sku, BigDecimal price) {
        return new ProductImportedMessage(UUID.randomUUID(), eventType, Instant.now(),
                new ProductImportedMessage.Data(sku, "Mouse", null, "peripherals", price, 1, true));
    }

    @Test
    void valid_message_is_mapped_and_handled() {
        when(useCase.handle(any())).thenReturn(Uni.createFrom().voidItem());
        var msg = message(ProductImportedMessage.EVENT_TYPE, "SKU-1", new BigDecimal("9.99"));

        consumer.consume(msg).subscribe().withSubscriber(UniAssertSubscriber.create()).awaitItem();

        var captor = ArgumentCaptor.forClass(ImportProductCommand.class);
        verify(useCase).handle(captor.capture());
        assertEquals("SKU-1", captor.getValue().sku());
        assertEquals(msg.eventId(), captor.getValue().sourceEventId());
    }

    @Test
    void use_case_failure_fails_the_uni() {
        when(useCase.handle(any())).thenReturn(Uni.createFrom().failure(new IllegalStateException("db down")));

        consumer.consume(message(ProductImportedMessage.EVENT_TYPE, "SKU-1", BigDecimal.ONE))
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .awaitFailure()
                .assertFailedWith(IllegalStateException.class, "db down");
    }

    @Test
    void invalid_message_fails_without_calling_use_case() {
        consumer.consume(message(ProductImportedMessage.EVENT_TYPE, "SKU NON VALIDO", new BigDecimal("-1")))
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .awaitFailure()
                .assertFailedWith(ConstraintViolationException.class);
        verifyNoInteractions(useCase);
    }

    @Test
    void null_payload_fails() {
        consumer.consume(null)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .awaitFailure()
                .assertFailedWith(IllegalArgumentException.class);
        verifyNoInteractions(useCase);
    }

    @Test
    void unknown_event_type_completes_without_handling() {
        consumer.consume(message("ProductDiscontinued", "SKU-1", BigDecimal.ONE))
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .awaitItem();
        verifyNoInteractions(useCase);
    }
}
