package com.example.catalog.adapter.in.messaging.kafka.mapper;

import com.example.catalog.adapter.in.messaging.kafka.message.ProductImportedMessage;
import com.example.catalog.application.command.ImportProductCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * Traduzione tra il contratto del messaggio Kafka e il contratto dell'application layer.
 * Stesse normalizzazioni dell'adapter REST (trim di sku, nome e categoria).
 */
@Mapper
public interface ProductMessageMapper {

    @Mapping(target = "sourceEventId", source = "eventId")
    @Mapping(target = "sku", source = "data.sku", qualifiedByName = "trim")
    @Mapping(target = "name", source = "data.name", qualifiedByName = "trim")
    @Mapping(target = "description", source = "data.description")
    @Mapping(target = "category", source = "data.category", qualifiedByName = "trim")
    @Mapping(target = "price", source = "data.price")
    @Mapping(target = "stock", source = "data.stock")
    @Mapping(target = "active", source = "data.active")
    ImportProductCommand toCommand(ProductImportedMessage message);

    @Named("trim")
    default String trim(String value) {
        return value == null ? null : value.trim();
    }
}
