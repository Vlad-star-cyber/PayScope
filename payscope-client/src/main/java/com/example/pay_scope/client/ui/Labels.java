package com.example.pay_scope.client.ui;

import java.util.Map;

/** Соответствие кодов справочников цветам меток и запасным русским наименованиям. */
public final class Labels {
    private Labels() {}

    public static final Map<String, String> STATUS = Map.of(
            "UNPAID", "Не оплачен", "PARTIALLY_PAID", "Частично оплачен", "OVERDUE", "Просрочен", "PAID", "Оплачен");
    public static final Map<String, String> METHOD = Map.of(
            "PREPAYMENT", "Предоплата", "ON_DELIVERY", "Оплата по факту", "INSTALLMENTS", "Оплата частями");
    public static final Map<String, String> CATEGORY = Map.of("HIGH", "Высокий", "MEDIUM", "Средний", "LOW", "Низкий");

    public static String statusKind(String code) {
        if (code == null) return "gray";
        return switch (code) {
            case "PAID" -> "green";
            case "PARTIALLY_PAID" -> "amber";
            case "OVERDUE" -> "red";
            default -> "gray";
        };
    }

    public static String methodKind(String code) {
        if (code == null) return "gray";
        return switch (code) {
            case "PREPAYMENT" -> "blue";
            case "ON_DELIVERY" -> "purple";
            case "INSTALLMENTS" -> "teal";
            default -> "gray";
        };
    }

    public static String categoryKind(String code) {
        if (code == null) return "gray";
        return switch (code) {
            case "HIGH" -> "green";
            case "MEDIUM" -> "amber";
            case "LOW" -> "red";
            default -> "gray";
        };
    }

    public static String categoryColor(String code) {
        return switch (categoryKind(code)) {
            case "green" -> "#1E9E5A";
            case "amber" -> "#D98A00";
            case "red" -> "#D64545";
            default -> "#6B7587";
        };
    }
}
