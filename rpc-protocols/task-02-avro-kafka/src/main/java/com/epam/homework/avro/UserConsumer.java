package com.epam.homework.avro;

import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import org.apache.avro.Schema;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;

import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/**
 * Usage: UserConsumer [writer|v1|v2] [idleSeconds]
 * <p>
 * Reads the topic from the beginning. {@code writer} deserializes with the schema each message was written with;
 * {@code v1} / {@code v2} force that version as the reader schema (Avro schema resolution).
 * The program stops after {@code idleSeconds} without new records (0 = run until interrupted).
 */
public class UserConsumer {

    private static final int MAGIC_BYTE = 0;
    private static final int HEADER_LENGTH = 5;
    private static final long NOT_STARTED = -1;

    public static void main(String[] args) {
        String reader = args.length > 0 ? args[0] : "writer";
        int idleSeconds = args.length > 1 ? Integer.parseInt(args[1]) : 0;

        String bootstrap = env("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092");
        String registryUrl = env("SCHEMA_REGISTRY_URL", "http://localhost:8081");
        Schema readerSchema = "writer".equals(reader) ? null : Schemas.load(reader);

        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "user-consumer-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        // Raw bytes are needed to show the wire format; the Avro decoding is done by hand below.
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class.getName());

        try (KafkaAvroDeserializer avro = new KafkaAvroDeserializer();
             KafkaConsumer<String, byte[]> consumer = new KafkaConsumer<>(props)) {
            avro.configure(Map.of("schema.registry.url", registryUrl), false);
            consumer.subscribe(List.of(Schemas.TOPIC));
            System.out.println("Consuming '" + Schemas.TOPIC + "' with reader schema: " + reader);

            long idleSince = NOT_STARTED;
            while (true) {
                ConsumerRecords<String, byte[]> records = consumer.poll(Duration.ofSeconds(1));
                if (idleSince == NOT_STARTED && !consumer.assignment().isEmpty()) {
                    idleSince = System.currentTimeMillis();
                }
                for (ConsumerRecord<String, byte[]> record : records) {
                    idleSince = System.currentTimeMillis();
                    print(record, avro, readerSchema, reader);
                }
                if (idleSeconds > 0 && idleSince != NOT_STARTED
                        && System.currentTimeMillis() - idleSince > idleSeconds * 1000L) {
                    System.out.println("No new records for " + idleSeconds + "s, stopping");
                    return;
                }
            }
        }
    }

    private static void print(ConsumerRecord<String, byte[]> record, KafkaAvroDeserializer avro,
                              Schema readerSchema, String reader) {
        byte[] payload = record.value();
        if (payload == null || payload.length < HEADER_LENGTH || payload[0] != MAGIC_BYTE) {
            System.err.printf("offset=%d | skipped: not a Confluent Avro payload%n", record.offset());
            return;
        }
        ByteBuffer header = ByteBuffer.wrap(payload);
        byte magic = header.get();
        int schemaId = header.getInt();

        try {
            Object value = readerSchema == null
                    ? avro.deserialize(Schemas.TOPIC, payload)
                    : avro.deserialize(Schemas.TOPIC, payload, readerSchema);
            System.out.printf("offset=%d | magic byte=%d, schema id (bytes 1-4)=%d | reader=%s | value=%s%n",
                    record.offset(), magic, schemaId, reader, value);
        } catch (SerializationException e) {
            System.err.printf("offset=%d | schema id=%d | cannot deserialize with reader=%s: %s%n",
                    record.offset(), schemaId, reader, e.getMessage());
        }
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
