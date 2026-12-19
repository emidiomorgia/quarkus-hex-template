package com.example.catalog.adapter.in.messaging.kafka.mapper;

import com.example.catalog.adapter.in.messaging.kafka.message.ProductImportedMessage;
import com.example.catalog.application.command.ImportProductCommand;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ProductMessageMapperTest {

    private final ProductMessageMapper mapper = Mappers.getMapper(ProductMessageMapper.class);

    @Test
    void maps_message_to_command_and_trims_text_fields() {
        UUID eventId = UUID.randomUUID();
        var message = new ProductImportedMessage(eventId, ProductImportedMessage.EVENT_TYPE, Instant.now(),
                new ProductImportedMessage.Data(" SKU-1 ", " Mouse ", "desc", " peripherals ",
                        new BigDecimal("19.90"), 3, false));

        ImportProductCommand command = mapper.toCommand(message);

        assertEquals(eventId, command.sourceEventId());
        assertEquals("SKU-1", command.sku());
        assertEquals("Mouse", command.name());
        assertEquals("desc", command.description());
        assertEquals("peripherals", command.category());
        assertEquals(new BigDecimal("19.90"), command.price());
        assertEquals(3, command.stock());
        assertFalse(command.active());
    }
}
