package com.example.pay_scope.client.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Безопасное чтение значений из JSON-ответа сервера (отсутствующее поле и null дают null). */
public final class J {
    private J() {}

    public static boolean has(JsonNode n, String f) {
        JsonNode v = n == null ? null : n.get(f);
        return v != null && !v.isNull();
    }

    public static JsonNode node(JsonNode n, String f) {
        return has(n, f) ? n.get(f) : null;
    }

    public static String s(JsonNode n, String f) { return has(n, f) ? n.get(f).asText() : null; }

    public static BigDecimal dec(JsonNode n, String f) {
        if (!has(n, f)) return null;
        JsonNode v = n.get(f);
        return v.isNumber() ? v.decimalValue() : new BigDecimal(v.asText());
    }

    public static BigDecimal dec0(JsonNode n, String f) {
        BigDecimal d = dec(n, f);
        return d == null ? BigDecimal.ZERO : d;
    }

    public static LocalDate date(JsonNode n, String f) {
        if (!has(n, f)) return null;
        JsonNode v = n.get(f);
        if (v.isArray() && v.size() >= 3) return LocalDate.of(v.get(0).asInt(), v.get(1).asInt(), v.get(2).asInt());
        return LocalDate.parse(v.asText());
    }

    public static Instant inst(JsonNode n, String f) {
        if (!has(n, f)) return null;
        JsonNode v = n.get(f);
        if (v.isNumber()) {
            BigDecimal d = v.decimalValue();
            long sec = d.longValue();
            long nanos = d.subtract(BigDecimal.valueOf(sec)).movePointRight(9).longValue();
            return Instant.ofEpochSecond(sec, nanos);
        }
        return Instant.parse(v.asText());
    }

    public static Integer integer(JsonNode n, String f) { return has(n, f) ? n.get(f).asInt() : null; }

    public static int i0(JsonNode n, String f) { return has(n, f) ? n.get(f).asInt() : 0; }

    public static long lng(JsonNode n, String f) { return has(n, f) ? n.get(f).asLong() : 0L; }

    public static Double dbl(JsonNode n, String f) { return has(n, f) ? n.get(f).asDouble() : null; }

    public static boolean bool(JsonNode n, String f) { return has(n, f) && n.get(f).asBoolean(); }

    public static <T> List<T> list(JsonNode n, String f, Function<JsonNode, T> mapper) {
        return listOf(node(n, f), mapper);
    }

    public static <T> List<T> listOf(JsonNode arr, Function<JsonNode, T> mapper) {
        List<T> out = new ArrayList<>();
        if (arr != null && arr.isArray()) for (JsonNode e : arr) out.add(mapper.apply(e));
        return out;
    }
}
