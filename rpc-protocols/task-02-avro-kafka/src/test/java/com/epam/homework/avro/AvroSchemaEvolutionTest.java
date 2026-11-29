package com.epam.homework.avro;

import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AvroSchemaEvolutionTest {

    private static final Schema V1 = Schemas.load("v1");
    private static final Schema V2 = Schemas.load("v2");

    private KafkaAvroSerializer serializer;
    private KafkaAvroDeserializer deserializer;

    @BeforeEach
    void setUp() {
        Map<String, Object> config = Map.of("schema.registry.url", "mock://avro-evolution-" + System.nanoTime());
        serializer = new KafkaAvroSerializer();
        serializer.configure(config, false);
        deserializer = new KafkaAvroDeserializer();
        deserializer.configure(config, false);
    }

    @Test
    void payloadStartsWithMagicByteAndSchemaId() {
        byte[] payload = serializer.serialize(Schemas.TOPIC, Schemas.user(V1, "Alice", 30));

        ByteBuffer buffer = ByteBuffer.wrap(payload);
        assertEquals(0, buffer.get());
        assertEquals(1, buffer.getInt());
    }

    @Test
    void differentSchemaVersionsGetDifferentSchemaIds() {
        byte[] v1 = serializer.serialize(Schemas.TOPIC, Schemas.user(V1, "Alice", 30));
        byte[] v2 = serializer.serialize(Schemas.TOPIC, Schemas.user(V2, "Bob", 41));

        int v1Id = ByteBuffer.wrap(v1, 1, 4).getInt();
        int v2Id = ByteBuffer.wrap(v2, 1, 4).getInt();

        assertNotEquals(v1Id, v2Id);
    }

    @Test
    void oldMessageReadWithNewSchemaGetsDefault() {
        byte[] v1 = serializer.serialize(Schemas.TOPIC, Schemas.user(V1, "Alice", 30));

        GenericRecord record = (GenericRecord) deserializer.deserialize(Schemas.TOPIC, v1, V2);

        assertEquals("Alice", record.get("name").toString());
        assertNull(record.get("email"));
    }

    @Test
    void newMessageReadWithOldSchemaDropsNewField() {
        byte[] v2 = serializer.serialize(Schemas.TOPIC, Schemas.user(V2, "Bob", 41));

        GenericRecord record = (GenericRecord) deserializer.deserialize(Schemas.TOPIC, v2, V1);

        assertEquals("Bob", record.get("name").toString());
        assertNull(record.getSchema().getField("email"));
    }
}
