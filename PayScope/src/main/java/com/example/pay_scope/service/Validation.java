package com.example.pay_scope.service;

import com.example.pay_scope.exception.BusinessException;

import java.math.BigDecimal;

/** Проверки форматов данных (FR-12). Сообщения указывают причину и способ исправления (NFR-17). */
public final class Validation {
    private Validation() {}

    public static String requiredText(String value, String field, String label, int maxLen) {
        if (value == null || value.isBlank()) {
            throw BusinessException.validation(field, "Поле «" + label + "» обязательно для заполнения.");
        }
        String t = value.trim();
        if (t.length() > maxLen) {
            throw BusinessException.validation(field,
                    "Поле «" + label + "» не должно быть длиннее " + maxLen + " символов.");
        }
        return t;
    }

    public static String optionalText(String value, String field, String label, int maxLen) {
        if (value == null || value.isBlank()) return null;
        return requiredText(value, field, label, maxLen);
    }

    public static <T> T required(T value, String field, String label) {
        if (value == null) {
            throw BusinessException.validation(field, "Поле «" + label + "» обязательно для заполнения.");
        }
        return value;
    }

    /** Сумма: положительная, не более двух знаков после запятой (NFR-22). Возвращает значение с масштабом 2. */
    public static BigDecimal positiveMoney(BigDecimal value, String field, String label) {
        required(value, field, label);
        if (value.signum() <= 0) {
            throw BusinessException.validation(field, "Поле «" + label + "» должно быть больше нуля.");
        }
        if (!hasKopecksPrecision(value)) {
            throw BusinessException.validation(field,
                    "Поле «" + label + "»: укажите сумму с точностью до копейки (два знака после запятой).");
        }
        return value.setScale(2);
    }

    public static boolean hasKopecksPrecision(BigDecimal value) {
        return value.stripTrailingZeros().scale() <= 2;
    }
}
