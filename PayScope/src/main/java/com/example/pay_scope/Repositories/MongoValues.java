package com.example.pay_scope.Repositories;

import org.bson.types.Decimal128;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;

final public class MongoValues {
    private MongoValues() {
    }

    public static BigDecimal decimal(Object value) {
        return switch (value) {
            case null -> BigDecimal.ZERO;
            case Decimal128 d -> d.bigDecimalValue();
            case BigDecimal b -> b;
            default -> new BigDecimal(value.toString());
        };
    }

    public static long longValue(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    public static Instant instant(Object value) {
        return value instanceof Date d ? d.toInstant() : null;
    }
}
