package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.*;

/** Экран «Клиенты» (UC-03): поиск, фильтр по категории рейтинга, действия над карточками. */
public final class ClientsView extends View {
    private static final int SIZE = 10;

    private record Data(List<ClientDto> clients, Map<String, RatingDto> ratings) {}

    private final TextField search = new TextField();
    private final ComboBox<Choice<RatingCat>> category =
            Ui.choices("Рейтинг: все", Refs.categories(), RatingCat::name);
    private final Map<String, Integer> contractCounts = new HashMap<>();
    private List<ClientDto> all = List.of();
    private Map<String, RatingDto> ratings = Map.of();
    private DataTable table;
    private Pager pager;
    private int page;
    private VBox host;

    @Override public String title() { return "Клиенты"; }
    @Override public String navKey() { return "clients"; }

    @Override
    public Node build() {
        search.setPromptText("Поиск по названию или УНП");
        search.setFocusTraversable(false);
        search.setPrefWidth(340);
        search.textProperty().addListener((o, a, b) -> { page = 0; refresh(); });
        category.valueProperty().addListener((o, a, b) -> { page = 0; refresh(); });
        HBox bar = Ui.row(10, search, category, Ui.spacer(),
                Ui.primary("+ Добавить клиента", () -> ClientFormDialog.open(null, this::reload)));
        host = new VBox();
        VBox root = new VBox(14, bar, host);
        reload();
        return root;
    }

    private void reload() {
        load(host, () -> {
            Map<String, RatingDto> map = new HashMap<>();
            for (RatingDto r : Api.ratings(null, null, false)) map.put(r.clientId(), r);
            return new Data(Api.allClients(), map);
        }, data -> {
            all = data.clients();
            ratings = data.ratings();
            table = new DataTable(Col.left("№", 0.5), Col.left("Клиент", 2.3), Col.left("УНП", 1.2),
                    Col.left("Контактное лицо", 1.5), Col.left("Телефон", 1.6), Col.center("Договоров", 0.9),
                    Col.center("Рейтинг", 0.9), Col.left("Действия", 2.7));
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
        RatingCat cat = Ui.value(category);
        List<ClientDto> filtered = all.stream()
                .filter(c -> q.isEmpty() || (c.name() != null && c.name().toLowerCase().contains(q))
                        || (c.unp() != null && c.unp().contains(q)))
                .filter(c -> cat == null || (ratings.get(c.id()) != null && cat.code().equals(ratings.get(c.id()).category())))
                .toList();
        int pages = Math.max(1, (int) Math.ceil(filtered.size() / (double) SIZE));
        page = Math.min(page, pages - 1);
        List<ClientDto> slice = filtered.subList(page * SIZE, Math.min(filtered.size(), (page + 1) * SIZE));

        table.clear();
        if (slice.isEmpty()) table.showEmpty("Клиенты не найдены");
        int n = page * SIZE;
        for (ClientDto c : slice) {
            n++;
            RatingDto r = ratings.get(c.id());
            Object rating = r == null ? Ui.muted("—") : Ui.scoreBadge(r.score(), r.category());
            Label cnt = new Label(contractCounts.containsKey(c.id()) ? String.valueOf(contractCounts.get(c.id())) : "…");
            cnt.getStyleClass().add("td");
            if (!contractCounts.containsKey(c.id())) {
                Async.run(() -> Api.contracts(c.id()).size(), k -> {
                    contractCounts.put(c.id(), k);
                    cnt.setText(String.valueOf(k));
                }, t -> cnt.setText("—"));
            }
            table.addRow(new Object[]{String.valueOf(n), DataTable.bold(c.name()), c.unp(), c.contactPerson(),
                    c.phone(), cnt, rating,
                    Ui.actions(Ui.link("Открыть", () -> App.shell().navigate(new ClientCardView(c.id()))),
                            Ui.link("Изменить", () -> ClientFormDialog.open(c, this::reload)),
                            Ui.link("Удалить", () -> confirmDelete(c)))},
                    () -> App.shell().navigate(new ClientCardView(c.id())));
        }
        pager.update(filtered.size(), page, SIZE, slice.size());
    }

    private void confirmDelete(ClientDto c) {
        Modal.confirm("Удаление клиента", "Удалить клиента «" + c.name() + "»? Действие необратимо. "
                + "Клиента с договорами удалить нельзя.", "Удалить", true, () ->
                Async.act(() -> Api.deleteClient(c.id()), () -> {
                    Toast.info("Клиент удалён.");
                    reload();
                }, Toast::error));
    }
}
