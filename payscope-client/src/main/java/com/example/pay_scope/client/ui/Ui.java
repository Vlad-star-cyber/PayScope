package com.example.pay_scope.client.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Фабрика типовых элементов интерфейса; внешний вид задаётся таблицей стилей css/app.css. */
public final class Ui {
    private Ui() {}

    /** Элемент выпадающего списка: подпись и значение (значение null означает «все»). */
    public record Choice<T>(String label, T value) {
        @Override public String toString() { return label; }
    }

    public record Crumb(String text, Runnable action) {}

    public static Label label(String text, String... styles) {
        Label l = new Label(text);
        l.getStyleClass().addAll(styles);
        return l;
    }

    public static Label muted(String text) { return label(text, "muted"); }

    public static Label cardTitle(String text) { return label(text, "card-title"); }

    public static Button primary(String text, Runnable action) { return button(text, "btn-primary", action); }

    public static Button secondary(String text, Runnable action) { return button(text, "btn-secondary", action); }

    public static Button danger(String text, Runnable action) { return button(text, "btn-danger", action); }

    private static Button button(String text, String style, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().addAll("btn", style);
        b.setOnAction(e -> action.run());
        return b;
    }

    public static Label link(String text, Runnable action) {
        Label l = label(text, "link");
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.setOnMouseClicked(e -> {
            e.consume();
            action.run();
        });
        return l;
    }

    /** Группа ссылок-действий строки таблицы, разделённых точкой. */
    public static HBox actions(Label... links) {
        HBox box = new HBox(4);
        box.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < links.length; i++) {
            if (i > 0) box.getChildren().add(label("·", "muted"));
            box.getChildren().add(links[i]);
        }
        return box;
    }

    public static Label badge(String text, String kind) {
        Label l = new Label(text);
        l.getStyleClass().addAll("badge", "badge-" + kind);
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    public static Label statusBadge(String code, String name) {
        return badge(name != null ? name : Refs.statusName(code), Labels.statusKind(code));
    }

    public static Label methodBadge(String code) { return badge(Refs.methodName(code), Labels.methodKind(code)); }

    public static Label categoryBadge(String code, String name) {
        return badge(name != null ? name : Labels.CATEGORY.getOrDefault(code, code), Labels.categoryKind(code));
    }

    public static Label scoreBadge(int score, String category) {
        return badge(String.valueOf(score), Labels.categoryKind(category));
    }

    public static VBox card(Node... children) {
        VBox c = new VBox(12, children);
        c.getStyleClass().add("card");
        return c;
    }

    public static HBox cardHeader(String title, Node... right) {
        HBox h = new HBox(8, cardTitle(title), spacer());
        h.setAlignment(Pos.CENTER_LEFT);
        h.getChildren().addAll(right);
        return h;
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    public static HBox row(double gap, Node... nodes) {
        HBox h = new HBox(gap, nodes);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    /** Строка равных по ширине блоков. */
    public static HBox equalRow(double gap, Node... nodes) {
        HBox h = new HBox(gap, nodes);
        for (Node n : nodes) {
            HBox.setHgrow(n, Priority.ALWAYS);
            if (n instanceof Region r) {
                r.setMaxWidth(Double.MAX_VALUE);
                r.setPrefWidth(10);
            }
        }
        return h;
    }

    /** Показатель: заголовок, крупное значение, пояснение. */
    public static VBox kpi(String title, String value, String sub, String valueStyle) {
        Label v = label(value, "kpi-value");
        if (valueStyle != null) v.getStyleClass().add(valueStyle);
        VBox box = new VBox(2, label(title, "kpi-title"), v);
        if (sub != null) box.getChildren().add(muted(sub));
        box.getStyleClass().addAll("card", "kpi");
        return box;
    }

    /** Пара «подпись – значение» для карточек сведений. */
    public static VBox keyValue(String key, Node value) {
        VBox b = new VBox(2, label(key, "kv-key"), value);
        return b;
    }

    public static VBox keyValue(String key, String value) {
        Label v = label(value == null || value.isBlank() ? "—" : value, "kv-value");
        v.setWrapText(true);
        return keyValue(key, v);
    }

    public static HBox breadcrumb(Crumb... crumbs) {
        HBox h = new HBox(6);
        h.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < crumbs.length; i++) {
            if (i > 0) h.getChildren().add(muted("/"));
            Crumb c = crumbs[i];
            h.getChildren().add(c.action() == null ? muted(c.text()) : link(c.text(), c.action()));
        }
        return h;
    }

    /** Выпадающий список-фильтр: первый элемент «prefix: все», остальные – по подписи. */
    public static <T> ComboBox<Choice<T>> choices(String allLabel, List<T> items, Function<T, String> text) {
        List<Choice<T>> list = new ArrayList<>();
        list.add(new Choice<>(allLabel, null));
        for (T it : items) list.add(new Choice<>(text.apply(it), it));
        ComboBox<Choice<T>> cb = new ComboBox<>();
        cb.getItems().addAll(list);
        cb.getSelectionModel().selectFirst();
        cb.setMinWidth(170);
        return cb;
    }

    public static <T> T value(ComboBox<Choice<T>> cb) {
        Choice<T> c = cb.getValue();
        return c == null ? null : c.value();
    }

    public static <T> void select(ComboBox<Choice<T>> cb, T value) {
        for (Choice<T> c : cb.getItems()) {
            if (java.util.Objects.equals(c.value(), value)) {
                cb.getSelectionModel().select(c);
                return;
            }
        }
    }

    public static DatePicker datePicker(String prompt, LocalDate initial) {
        DatePicker dp = new DatePicker(initial);
        dp.setPromptText(prompt);
        dp.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(LocalDate d) { return d == null ? "" : Fmt.date(d); }
            @Override public LocalDate fromString(String s) { return s == null || s.isBlank() ? null : Fmt.parseDate(s); }
        });
        dp.setEditable(true);
        dp.setPrefWidth(150);
        return dp;
    }

    /** Панель фильтров: белая карточка с элементами в одну строку. */
    public static HBox filterBar(Node... nodes) {
        HBox h = new HBox(10, nodes);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("filter-bar");
        return h;
    }

    public static Node spinner() {
        ProgressIndicator pi = new ProgressIndicator();
        pi.setPrefSize(36, 36);
        StackPane p = new StackPane(pi);
        p.setPadding(new Insets(40));
        return p;
    }

    public static Node errorPanel(Throwable t, Runnable retry) {
        Label msg = label(Toast.message(t), "error-text");
        msg.setWrapText(true);
        VBox box = new VBox(10, label("Не удалось загрузить данные", "card-title"), msg, secondary("Повторить", retry));
        box.getStyleClass().add("card");
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static Node empty(String text) {
        Label l = muted(text);
        StackPane p = new StackPane(l);
        p.setPadding(new Insets(28));
        return p;
    }

    /** Дополняет список-фильтр элементами (например, после загрузки справочника клиентов). */
    public static <T> void addChoices(ComboBox<Choice<T>> cb, List<T> items, Function<T, String> text) {
        for (T it : items) cb.getItems().add(new Choice<>(text.apply(it), it));
    }

    /** Полоса прогресса: доля от 0 до 1 и цвет заливки. */
    public static StackPane progress(double ratio, String color) {
        Region fill = new Region();
        fill.setPrefHeight(8);
        fill.setStyle("-fx-background-radius:4; -fx-background-color:" + color + ";");
        StackPane track = new StackPane(fill);
        track.getStyleClass().add("progress-track");
        track.setAlignment(Pos.CENTER_LEFT);
        double r = Math.max(0, Math.min(1, ratio));
        fill.maxWidthProperty().bind(track.widthProperty().multiply(r));
        fill.prefWidthProperty().bind(track.widthProperty().multiply(r));
        return track;
    }
}
