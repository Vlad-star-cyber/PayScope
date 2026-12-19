package com.example.pay_scope.client.ui;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Форматирование значений для отображения (русская локаль, часовой пояс компании). */
public final class Fmt {
    public static final ZoneId ZONE = ZoneId.of("Europe/Minsk");
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZONE);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd.MM").withZone(ZONE);
    private static final DecimalFormat MONEY;

    static {
        DecimalFormatSymbols s = new DecimalFormatSymbols();
        s.setGroupingSeparator('\u00A0');
        s.setDecimalSeparator(',');
        MONEY = new DecimalFormat("#,##0.00", s);
    }

    private Fmt() {}

    public static String money(BigDecimal v) {
        if (v == null) return "—";
        synchronized (MONEY) { return MONEY.format(v); }
    }

    public static String byn(BigDecimal v) { return v == null ? "—" : money(v) + " BYN"; }

    public static String date(LocalDate d) { return d == null ? "—" : D.format(d); }

    public static String dateTime(Instant i) { return i == null ? "—" : DT.format(i); }

    public static String dateOf(Instant i) { return i == null ? "—" : D.format(i.atZone(ZONE).toLocalDate()); }

    public static String shortDate(Instant i) { return i == null ? "" : SHORT.format(i); }

    public static LocalDate localDate(Instant i) { return i.atZone(ZONE).toLocalDate(); }

    public static String num1(Double v) {
        if (v == null) return "—";
        return String.format(java.util.Locale.forLanguageTag("ru"), "%.1f", v);
    }

    public static String days(Integer d) { return d == null ? "—" : String.valueOf(d); }

    public static String percent(double v) { return num1(v) + " %"; }

    /** Номер счёта для отображения: сервер хранит только идентификатор, поэтому номер строится из его хвоста. */
    public static String invoiceNo(String id) {
        if (id == null) return "—";
        String tail = id.length() > 6 ? id.substring(id.length() - 6) : id;
        return "С-" + tail.toUpperCase();
    }

    /** Разбор суммы из поля ввода: допускает пробелы и запятую; пустая строка даёт null. */
    public static BigDecimal parseMoney(String text) {
        if (text == null) return null;
        String t = text.replace("\u00A0", "").replace(" ", "").replace(',', '.').trim();
        if (t.isEmpty()) return null;
        return new BigDecimal(t);
    }

    public static LocalDate parseDate(String text) {
        try { return LocalDate.parse(text.trim(), D); } catch (DateTimeParseException | NullPointerException e) { return null; }
    }

    public static DateTimeFormatter dateFormatter() { return D; }

    /** Подпись задержки оплаты: положительная – просрочка, 0 – в срок, отрицательная – досрочно. */
    public static String delayText(Integer d) {
        if (d == null) return "—";
        if (d > 0) return d + " дн. (просрочка)";
        if (d == 0) return "0 дн. (в срок)";
        return d + " дн. (досрочно)";
    }
}
