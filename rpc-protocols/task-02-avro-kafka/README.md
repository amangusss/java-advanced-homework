# Task 2 - Avro + Kafka

A Kafka producer and consumer that serialize messages with **Avro** and a **Confluent Schema Registry**, and a
demonstration of what happens to the schema id when the schema changes.

| Piece | What it is |
|---|---|
| `docker-compose.yml` | Kafka (KRaft, single node, `localhost:9092`) and Schema Registry (`http://localhost:8081`), Confluent Platform 8.1.7 |
| `src/main/resources/avro/user-v1.avsc` | `User { name, age }` |
| `src/main/resources/avro/user-v2.avsc` | `User { name, age, email }`, `email` is `["null","string"]` with `default: null` (BACKWARD compatible with v1) |
| `UserProducer` | `[v1\|v2] [name] [age]`: sends one `User` serialized with the chosen schema, prints the registry id |
| `UserConsumer` | `[writer\|v1\|v2] [idleSeconds]`: reads the topic from the beginning, prints bytes 0-4 of every payload and the decoded value |
| `AvroSchemaEvolutionTest` | no Kafka needed (mock registry): wire format, different ids, reading old data with the new schema and vice versa |

The schemas are loaded from `src/main/resources/avro` and used as `GenericRecord`; no code generation is needed.
Both schema versions share the full name `com.epam.homework.avro.User`, which Avro schema resolution requires.

## Wire format

Every Avro value written by the Confluent serializer is:

```
byte 0      magic byte, always 0
bytes 1-4   schema id in the Schema Registry (big-endian int)
bytes 5-..  the Avro binary body
```

The consumer reads the id straight from bytes 1-4 and only then lets `KafkaAvroDeserializer` fetch the schema.

## Run

```
# 1. start Kafka and Schema Registry
docker compose up -d

# 2. create the topic
docker exec avro-kafka kafka-topics --bootstrap-server kafka:29092 --create --topic users --partitions 1 --replication-factor 1

# 3. produce with schema v1, then with schema v2
mvn -q compile
mvn -q exec:java -Dexec.mainClass=com.epam.homework.avro.UserProducer -Dexec.args="v1 Alice 30"
mvn -q exec:java -Dexec.mainClass=com.epam.homework.avro.UserProducer -Dexec.args="v2 Bob 41"

# 4. consume with the writer's schema, then forcing v1 and v2 as the reader schema
mvn -q exec:java -Dexec.mainClass=com.epam.homework.avro.UserConsumer -Dexec.args="writer 8"
mvn -q exec:java -Dexec.mainClass=com.epam.homework.avro.UserConsumer -Dexec.args="v1 8"
mvn -q exec:java -Dexec.mainClass=com.epam.homework.avro.UserConsumer -Dexec.args="v2 8"

# 5. look at the registry
curl http://localhost:8081/subjects/users-value/versions

# 6. stop
docker compose down
```

The second argument of the consumer is the idle timeout in seconds after which it exits (`0` = run until Ctrl+C);
it is counted from the moment partitions are assigned, so a slow group join does not trigger it. Records that are not
Confluent Avro payloads (null, shorter than 5 bytes, wrong magic byte) or cannot be deserialized are reported and skipped.
`KAFKA_BOOTSTRAP_SERVERS` and `SCHEMA_REGISTRY_URL` override the default addresses.

## Result

Producer:

```
Sent {"name": "Alice", "age": 30} with schema v1 (registry id=1) to users-0@0
Sent {"name": "Bob", "age": 41, "email": "bob@example.com"} with schema v2 (registry id=2) to users-0@1
```

Schema Registry (`users-value` is `<topic>-value`, the default subject naming):

```
GET /subjects                      ["users-value"]
GET /subjects/users-value/versions [1,2]
GET /config                        {"compatibilityLevel":"BACKWARD"}
```

Consumer, schema each message was written with (`writer`):

```
offset=0 | magic byte=0, schema id (bytes 1-4)=1 | reader=writer | value={"name": "Alice", "age": 30}
offset=1 | magic byte=0, schema id (bytes 1-4)=2 | reader=writer | value={"name": "Bob", "age": 41, "email": "bob@example.com"}
```

Consumer with a **different** schema than the one used for writing:

```
reader=v1:  offset=1 | schema id=2 | {"name": "Bob", "age": 41}                          <- email is dropped
reader=v2:  offset=0 | schema id=1 | {"name": "Alice", "age": 30, "email": null}         <- default is filled in
```

What to observe:

- The schema id in bytes 1-4 changes from `1` to `2` together with the schema version, and matches the version list in
  the registry. It does not depend on the reader schema.
- The payload only carries the id, never the schema; the consumer resolves the writer schema through the registry and
  adapts the data to its own reader schema.
- A schema that is not BACKWARD compatible (for example a new field without a default) is rejected by the registry with
  HTTP 409 when the producer tries to register it.

## Build and test

```
mvn verify
```

> On a machine whose user-profile path contains a parenthesis, surefire cannot start its forked JVM; run the tests
> in-process: `mvn verify -DforkCount=0`.
