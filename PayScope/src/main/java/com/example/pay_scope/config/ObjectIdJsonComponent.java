package com.example.pay_scope.config;

import org.bson.types.ObjectId;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

/**
 * ObjectId передаётся в JSON строкой ("665f..."), а не объектом {timestamp, date}.
 * Рассчитано на Jackson 3 (Spring Boot 4). Для Jackson 2 замените пакеты на com.fasterxml.jackson.*.
 */
@JacksonComponent
public class ObjectIdJsonComponent {

    public static class Serializer extends ValueSerializer<ObjectId> {
        @Override
        public void serialize(ObjectId value, JsonGenerator gen, SerializationContext ctxt) {
            gen.writeString(value.toHexString());
        }
    }

    public static class Deserializer extends ValueDeserializer<ObjectId> {
        @Override
        public ObjectId deserialize(JsonParser p, DeserializationContext ctxt) {
            String s = p.getString();
            return s == null || s.isBlank() ? null : new ObjectId(s);
        }
    }
}