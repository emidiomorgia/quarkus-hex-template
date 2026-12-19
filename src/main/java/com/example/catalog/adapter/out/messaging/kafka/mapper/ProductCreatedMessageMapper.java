package com.example.catalog.adapter.out.messaging.kafka.mapper;

import com.example.catalog.adapter.out.messaging.kafka.message.ProductCreatedMessage;
import com.example.catalog.domain.model.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.UUID;

/** Product -> messaggio Kafka in uscita. Id e istante dell'evento sono decisi dall'adapter. */
@Mapper
public interface ProductCreatedMessageMapper {

    @Mapping(target = "eventId", source = "eventId")
    @Mapping(target = "eventType", constant = ProductCreatedMessage.EVENT_TYPE)
    @Mapping(target = "occurredAt", source = "occurredAt")
    @Mapping(target = "data", source = "product")
    ProductCreatedMessage toMessage(Product product, UUID eventId, Instant occurredAt);

    ProductCreatedMessage.Data toData(Product product);
}
