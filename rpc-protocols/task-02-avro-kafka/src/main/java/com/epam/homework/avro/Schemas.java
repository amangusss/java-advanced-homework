package com.epam.homework.avro;

import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

public final class Schemas {

    public static final String TOPIC = "users";

    private Schemas() {
    }

    public static Schema load(String version) {
        String resource = "/avro/user-" + version + ".avsc";
        try (InputStream in = Schemas.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalArgumentException("Unknown schema version '" + version + "', expected v1 or v2");
            }
            return new Schema.Parser().parse(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static GenericRecord user(Schema schema, String name, int age) {
        GenericRecord user = new GenericData.Record(schema);
        user.put("name", name);
        user.put("age", age);
        if (schema.getField("email") != null) {
            user.put("email", name.toLowerCase() + "@example.com");
        }
        return user;
    }
}
