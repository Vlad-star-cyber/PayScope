package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.RatingCat;
import com.example.pay_scope.client.model.Models.RatingDto;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/** Экран «Рейтинг клиентов по платёжной дисциплине» (UC-13). */
public final class RatingsView extends View {
    private static final int SIZE = 10;

    private final TextField search = new TextField();
    private final ComboBox<Choice<RatingCat>> category = Ui.choices("Категория: все", Refs.categories(), RatingCat::name);
    private final ComboBox<Choice<Boolean>> sort = new ComboBox<>();
    private final VBox host = new VBox();
    private List<RatingDto> loaded = List.of();
    private DataTable table;
    private Pager pager;
    private int page;

    @Override public String title() { return "Рейтинг клиентов по платёжной дисциплине"; }
    @Override public String navKey() { return "ratings"; }

    @Override
    public Node build() {
        search.setPromptText("Поиск клиента");
        search.setFocusTraversable(false);
        search.setPrefWidth(340);
        sort.getItems().addAll(new Choice<>("Сортировка: рейтинг ↓", false), new Choice<>("Сортировка: рейтинг ↑", true));
        sort.getSelectionModel().selectFirst();
        search.textProperty().addListener((o, a, b) -> { page = 0; refresh(); });
        category.valueProperty().addListener((o, a, b) -> { page = 0; reload(); });
        sort.valueProperty().addListener((o, a, b) -> { page = 0; reload(); });
        reloadInto();
        return new VBox(14, Ui.row(10, search, category, sort), host);
    }

    private void reload() { reloadInto(); }

    private void reloadInto() {
        RatingCat c = Ui.value(category);
        boolean asc = sort.getValue() != null && Boolean.TRUE.equals(sort.getValue().value());
        load(host, () -> Api.ratings(c == null ? null : c.min(), c == null ? null : c.max(), asc), list -> {
            loaded = list;
            table = new DataTable(Col.left("№", 0.5), Col.left("Клиент", 2.4), Col.left("Рейтинг (0–100)", 2),
                    Col.left("Дата расчёта", 1.2), Col.center("Просрочек", 1), Col.right("Ср. задержка, дн.", 1.4),
                    Col.left("Категория", 1.2));
            pager = new Pager(p -> { page = p; refresh(); });
            VBox card = new VBox(table, pager);
            card.getStyleClass().add("table-card");
            refresh();
            return card;
        });
    }

    private void refresh() {
        if (table == null) return;
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        List<RatingDto> filtered = loaded.stream()
                .filter(r -> q.isEmpty() || (r.clientName() != null && r.clientName().toLowerCase().contains(q))).toList();
        int pages = Math.max(1, (int) Math.ceil(filtered.size() / (double) SIZE));
        page = Math.min(page, pages - 1);
        List<RatingDto> slice = filtered.subList(page * SIZE, Math.min(filtered.size(), (page + 1) * SIZE));
        table.clear();
        if (slice.isEmpty()) table.showEmpty(loaded.isEmpty() ? "Рейтинги ещё не рассчитаны" : "Клиенты не найдены");
        int n = page * SIZE;
        for (RatingDto r : slice) {
            n++;
            table.addRow(new Object[]{String.valueOf(n), DataTable.bold(r.clientName()), scoreBar(r),
                            Fmt.dateOf(r.calculatedAt()), r.delayedInvoicesCount() == null ? "—" : r.delayedInvoicesCount().toString(),
                            Fmt.num1(r.avgDelayDays()), Ui.categoryBadge(r.category(), r.categoryName())},
                    () -> App.shell().navigate(new RatingDetailsView(r.clientId(), r.clientName())));
        }
        pager.update(filtered.size(), page, SIZE, slice.size());
    }

    private static Node scoreBar(RatingDto r) {
        Region fill = new Region();
        fill.setPrefHeight(6);
        fill.setMaxWidth(90.0 * r.score() / 100.0);
        fill.setPrefWidth(90.0 * r.score() / 100.0);
        fill.setStyle("-fx-background-radius:3; -fx-background-color:" + Labels.categoryColor(r.category()) + ";");
        StackPane track = new StackPane(fill);
        track.getStyleClass().add("rating-track");
        track.setAlignment(Pos.CENTER_LEFT);
        HBox box = Ui.row(10, track, Ui.label(String.valueOf(r.score()), "td-bold"));
        return box;
    }
}
