package com.example.pay_scope.client.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.function.IntConsumer;

/** Постраничная навигация: «Показано 1–8 из 120» и кнопки страниц. Номера страниц – с нуля. */
public final class Pager extends HBox {
    private final IntConsumer onPage;
    private final Label info = Ui.muted("");
    private final HBox buttons = new HBox(6);

    public Pager(IntConsumer onPage) {
        this.onPage = onPage;
        getStyleClass().add("pager");
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(12, 16, 12, 16));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        getChildren().addAll(info, sp, buttons);
    }

    public void update(long total, int page, int size, int shown) {
        int pages = (int) Math.max(1, Math.ceil(total / (double) Math.max(1, size)));
        long from = total == 0 ? 0 : (long) page * size + 1;
        long to = (long) page * size + shown;
        info.setText(total == 0 ? "Записей нет" : "Показано " + from + "–" + to + " из " + total);
        buttons.getChildren().clear();
        if (pages <= 1) return;
        buttons.getChildren().add(nav("‹", page - 1, page > 0));
        int start = Math.max(0, Math.min(page - 2, pages - 5));
        int end = Math.min(pages, start + 5);
        if (start > 0) {
            buttons.getChildren().add(num(0, page));
            if (start > 1) buttons.getChildren().add(Ui.muted("…"));
        }
        for (int i = start; i < end; i++) buttons.getChildren().add(num(i, page));
        if (end < pages) {
            if (end < pages - 1) buttons.getChildren().add(Ui.muted("…"));
            buttons.getChildren().add(num(pages - 1, page));
        }
        buttons.getChildren().add(nav("›", page + 1, page < pages - 1));
    }

    private Button num(int index, int current) {
        Button b = new Button(String.valueOf(index + 1));
        b.getStyleClass().add("page-btn");
        if (index == current) b.getStyleClass().add("page-btn-active");
        b.setOnAction(e -> onPage.accept(index));
        return b;
    }

    private Button nav(String text, int target, boolean enabled) {
        Button b = new Button(text);
        b.getStyleClass().add("page-btn");
        b.setDisable(!enabled);
        b.setOnAction(e -> onPage.accept(target));
        return b;
    }
}
