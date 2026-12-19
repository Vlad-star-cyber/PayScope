package com.example.pay_scope.client.ui;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.RatingCat;
import com.example.pay_scope.client.model.Models.Ref;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Кэш нормативно-справочных данных, загружаемых с сервера после входа (списки выбора на формах). */
public final class Refs {
    private static List<Ref> statuses = fallback(Labels.STATUS, "UNPAID", "PARTIALLY_PAID", "OVERDUE", "PAID");
    private static List<Ref> methods = fallback(Labels.METHOD, "PREPAYMENT", "ON_DELIVERY", "INSTALLMENTS");
    private static List<Ref> bankResults = List.of(new Ref("PROCESSED", "Проведён"), new Ref("REJECTED", "Отклонён"),
            new Ref("PENDING", "В обработке"));
    private static List<Ref> reasons = List.of(new Ref("BANK_REJECTED", "Отклонена банком"),
            new Ref("BANK_PENDING", "Находится в обработке"), new Ref("VALIDATION_FAILED", "Не прошла проверку"),
            new Ref("DUPLICATE", "Повторяет внесённую ранее"));
    private static List<Ref> roles = List.of(new Ref("ADMIN", "Администратор системы"), new Ref("CLIENT", "Клиент"));
    private static List<RatingCat> categories = List.of(new RatingCat("HIGH", "Высокий", 80, 100),
            new RatingCat("MEDIUM", "Средний", 50, 79), new RatingCat("LOW", "Низкий", 0, 49));

    private Refs() {}

    /** Загружает справочники; при ошибке остаются значения по умолчанию, совпадающие со скриптом базы данных. */
    public static void load() {
        try { statuses = Api.reference("invoice-statuses"); } catch (RuntimeException ignored) { }
        try { methods = Api.reference("payment-methods"); } catch (RuntimeException ignored) { }
        try { bankResults = Api.reference("bank-results"); } catch (RuntimeException ignored) { }
        try { reasons = Api.reference("journal-reasons"); } catch (RuntimeException ignored) { }
        try { roles = Api.reference("roles"); } catch (RuntimeException ignored) { }
        try { categories = Api.ratingCategories(); } catch (RuntimeException ignored) { }
    }

    public static List<Ref> statuses() { return statuses; }
    public static List<Ref> methods() { return methods; }
    public static List<Ref> bankResults() { return bankResults; }
    public static List<Ref> reasons() { return reasons; }
    public static List<Ref> roles() { return roles; }
    public static List<RatingCat> categories() { return categories; }

    public static RatingCat category(String code) {
        return categories.stream().filter(c -> c.code().equals(code)).findFirst().orElse(null);
    }

    public static String methodName(String code) {
        if (code == null) return "—";
        return methods.stream().filter(r -> r.code().equals(code)).map(Ref::name).findFirst()
                .orElse(Labels.METHOD.getOrDefault(code, code));
    }

    public static String statusName(String code) {
        if (code == null) return "—";
        return statuses.stream().filter(r -> r.code().equals(code)).map(Ref::name).findFirst()
                .orElse(Labels.STATUS.getOrDefault(code, code));
    }

    private static List<Ref> fallback(Map<String, String> names, String... order) {
        List<Ref> l = new ArrayList<>();
        for (String c : order) l.add(new Ref(c, names.get(c)));
        return l;
    }
}
