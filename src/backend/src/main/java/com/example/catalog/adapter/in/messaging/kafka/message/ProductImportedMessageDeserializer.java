package com.example.catalog.adapter.in.messaging.kafka.message;

import io.quarkus.kafka.client.serialization.ObjectMapperDeserializer;

/** Deserializzatore JSON (ObjectMapper di Quarkus) del valore dei record Kafka in ingresso. */
public class ProductImportedMessageDeserializer extends ObjectMapperDeserializer<ProductImportedMessage> {

    public ProductImportedMessageDeserializer() {
        super(ProductImportedMessage.class);
    }
}
