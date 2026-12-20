package com.example.catalog.adapter.in.messaging.kafka;

import com.example.catalog.adapter.in.messaging.kafka.mapper.ProductMessageMapper;
import com.example.catalog.adapter.in.messaging.kafka.message.ProductImportedMessage;
import com.example.catalog.application.command.ImportProductCommand;
import com.example.catalog.application.port.in.ImportProductUseCase;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/** Unit test del consumer: use case mock, mapper e validator reali, nessun broker. */
@ExtendWith(MockitoExtension.class)
class ProductImportedConsumerUnitTest {

    private static jakarta.validation.ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock
    ImportProductUseCase useCase;

    private ProductImportedConsumer consumer;

    @BeforeAll
    static void initValidator() {
        // Interpolatore senza Expression Language: basta per verificare le violazioni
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
        consumer = new ProductImportedConsumer(useCase, Mappers.getMapper(ProductMessageMapper.class), validator);
    }

    private static ProductImportedMessage message(String eventType, String sku, BigDecimal price) {
        return new ProductImportedMessage(UUID.randomUUID(), eventType, Instant.now(),
                new ProductImportedMessage.Data(sku, "Mouse", null, "peripherals", price, 1, true));
    }

    @Test
    void valid_message_is_mapped_and_handled() {
        var msg = message(ProductImportedMessage.EVENT_TYPE, "SKU-1", new BigDecimal("9.99"));

        consumer.consume(msg);

        var captor = ArgumentCaptor.forClass(ImportProductCommand.class);
        verify(useCase).handle(captor.capture());
        assertEquals(msg.eventId(), captor.getValue().sourceEventId());
        assertEquals("SKU-1", captor.getValue().sku());
    }

    @Test
    void invalid_message_is_rejected_without_calling_use_case() {
        var msg = message(ProductImportedMessage.EVENT_TYPE, "SKU NON VALIDO", new BigDecimal("-1"));

        var ex = assertThrows(ConstraintViolationException.class, () -> consumer.consume(msg));

        assertEquals(2, ex.getConstraintViolations().size());
        verifyNoInteractions(useCase);
    }

    @Test
    void missing_data_is_rejected() {
        var msg = new ProductImportedMessage(UUID.randomUUID(), ProductImportedMessage.EVENT_TYPE, Instant.now(), null);

        assertThrows(ConstraintViolationException.class, () -> consumer.consume(msg));
        verifyNoInteractions(useCase);
    }

    @Test
    void null_payload_from_failed_deserialization_is_rejected() {
        assertThrows(IllegalArgumentException.class, () -> consumer.consume(null));
        verifyNoInteractions(useCase);
    }

    @Test
    void unknown_event_type_is_ignored() {
        consumer.consume(message("ProductDiscontinued", "SKU-1", BigDecimal.ONE));

        verifyNoInteractions(useCase);
    }
}
