package com.epam.homework.avro;

import io.confluent.kafka.schemaregistry.avro.AvroSchema;
import io.confluent.kafka.schemaregistry.client.CachedSchemaRegistryClient;
import io.confluent.kafka.schemaregistry.client.SchemaRegistryClient;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericRecord;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;

/** Usage: UserProducer [v1|v2] [name] [age] - sends one User serialized with the chosen schema version. */
public class UserProducer {

    public static void main(String[] args) throws Exception {
        String version = args.length > 0 ? args[0] : "v1";
        String name = args.length > 1 ? args[1] : "Alice";
        int age = args.length > 2 ? Integer.parseInt(args[2]) : 30;

        String bootstrap = env("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092");
        String registryUrl = env("SCHEMA_REGISTRY_URL", "http://localhost:8081");

        Schema schema = Schemas.load(version);
        GenericRecord user = Schemas.user(schema, name, age);

        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, KafkaAvroSerializer.class.getName());
        props.put("schema.registry.url", registryUrl);

        try (KafkaProducer<String, GenericRecord> producer = new KafkaProducer<>(props)) {
            RecordMetadata metadata = producer.send(new ProducerRecord<>(Schemas.TOPIC, name, user)).get();

            SchemaRegistryClient registry = new CachedSchemaRegistryClient(registryUrl, 10);
            int schemaId = registry.getId(Schemas.TOPIC + "-value", new AvroSchema(schema));

            System.out.printf("Sent %s with schema %s (registry id=%d) to %s-%d@%d%n",
                    user, version, schemaId, metadata.topic(), metadata.partition(), metadata.offset());
        }
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
