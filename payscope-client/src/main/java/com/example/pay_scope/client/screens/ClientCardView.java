package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Crumb;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Экран «Карточка клиента»: контактные сведения, платёжная дисциплина, договоры (UC-03, UC-04). */
public final class ClientCardView extends View {

    private record ContractRow(ContractDto contract, int deals, int invoices, BigDecimal sum) {}

    private record Data(ClientDto client, List<ContractRow> contracts, RatingDetails rating,
                        BigDecimal debt, long overdue) {}

    private final String clientId;

    public ClientCardView(String clientId) { this.clientId = clientId; }

    @Override public String title() { return "Карточка клиента"; }
    @Override public String navKey() { return "clients"; }

    @Override
    public Node build() {
        VBox root = new VBox(14);
        load(root, () -> {
            ClientDto client = Api.client(clientId);
            List<ContractRow> rows = new ArrayList<>();
            for (ContractDto c : Api.contracts(clientId)) {
                List<DealWithInvoices> deals = Api.dealsWithInvoices(c.id());
                int invoices = 0;
                BigDecimal sum = BigDecimal.ZERO;
                for (DealWithInvoices d : deals) {
                    invoices += d.invoices().size();
                    for (InvoiceDto i : d.invoices()) sum = sum.add(i.amount());
                }
                rows.add(new ContractRow(c, deals.size(), invoices, sum));
            }
            RatingDetails rating = null;
            try { rating = Api.ratingDetails(clientId); } catch (RuntimeException ignored) { }
            BigDecimal debt = Api.invoices(clientId, null, null, null, 0, 1).totalDebt();
            long overdue = Api.invoices(clientId, "OVERDUE", null, null, 0, 1).page().totalElements();
            return new Data(client, rows, rating, debt, overdue);
        }, d -> render(root, d));
        return root;
    }

    private Node render(VBox root, Data d) {
        ClientDto c = d.client();
        HBox crumbs = Ui.breadcrumb(new Crumb("Клиенты", () -> App.shell().navigate(new ClientsView())),
                new Crumb(c.name(), null));

        GridPane info = new GridPane();
        info.setHgap(24);
        info.setVgap(12);
        info.add(Ui.keyValue("Наименование", c.name()), 0, 0);
        info.add(Ui.keyValue("УНП", c.unp()), 1, 0);
        info.add(Ui.keyValue("Контактное лицо", c.contactPerson()), 0, 1);
        info.add(Ui.keyValue("Телефон", c.phone()), 1, 1);
        GridPane.setColumnSpan(info.getChildren().get(0), 1);
        VBox email = Ui.keyValue("Email", c.email());
        info.add(email, 0, 2, 2, 1);
        info.add(Ui.keyValue("Адрес", c.address()), 0, 3, 2, 1);
        ColumnConstraints cc = new ColumnConstraints();
        cc.setPercentWidth(55);
        ColumnConstraints cc2 = new ColumnConstraints();
        cc2.setPercentWidth(45);
        info.getColumnConstraints().addAll(cc, cc2);

        HBox buttons = Ui.equalRow(12,
                Ui.secondary("Изменить", () -> ClientFormDialog.open(c, this::reloadPage)),
                Ui.danger("Удалить", () -> confirmDelete(c)));
        VBox contacts = Ui.card(Ui.cardTitle("Контактные сведения"), info, buttons);

        VBox discipline = Ui.card(Ui.cardTitle("Платёжная дисциплина"));
        RatingDetails rd = d.rating();
        if (rd == null || rd.current() == null) {
            discipline.getChildren().add(Ui.muted("Рейтинг не рассчитан"));
        } else {
            RatingDto cur = rd.current();
            javafx.scene.control.Label score = Ui.label(String.valueOf(cur.score()), "big-score");
            score.setStyle("-fx-text-fill:" + Labels.categoryColor(cur.category()) + ";");
            VBox meta = new VBox(4, Ui.categoryBadge(cur.category(), cur.categoryName()),
                    Ui.muted("Рассчитан " + Fmt.dateOf(cur.calculatedAt())));
            meta.setAlignment(Pos.CENTER_LEFT);
            HBox top = Ui.row(14, score, meta);
            Node spark = Charts.sparkline(rd.dynamics());
            HBox links = Ui.row(10, Ui.link("Динамика рейтинга →", () -> openRating(c)), Ui.spacer(),
                    Ui.secondary("Подробнее", () -> openRating(c)));
            discipline.getChildren().addAll(top, spark, links);
        }
        VBox left = new VBox(14, contacts, discipline);
        left.setPrefWidth(400);
        left.setMinWidth(380);
        left.setMaxWidth(420);

        DataTable t = new DataTable(Col.left("№ договора", 1.3), Col.left("Дата", 1), Col.left("Способ оплаты", 1.5),
                Col.center("Сделок", 0.7), Col.center("Счетов", 0.7), Col.right("Сумма счетов", 1.2),
                Col.left("Действия", 1.8));
        for (ContractRow r : d.contracts()) {
            ContractDto k = r.contract();
            t.addRow(new Object[]{DataTable.bold(k.number()), Fmt.date(k.date()), Ui.methodBadge(k.paymentMethod()),
                            String.valueOf(r.deals()), String.valueOf(r.invoices()), Fmt.money(r.sum()),
                            Ui.actions(Ui.link("Открыть", () -> App.shell().navigate(new ContractCardView(k.id()))),
                                    Ui.link("Изм.", () -> ContractFormDialog.open(c, k, this::reloadPage)),
                                    Ui.link("Удал.", () -> confirmDeleteContract(k)))},
                    () -> App.shell().navigate(new ContractCardView(k.id())));
        }
        if (d.contracts().isEmpty()) t.showEmpty("Договоров нет");

        HBox debtBar = new HBox(Ui.muted("Задолженность клиента:  "),
                Ui.label(Fmt.byn(d.debt()), d.debt().signum() > 0 ? "td-bold" : "td-bold"), Ui.spacer(),
                Ui.muted("Просроченных счетов: " + d.overdue()));
        debtBar.setAlignment(Pos.CENTER_LEFT);
        debtBar.getStyleClass().add("summary-bar-gray");
        if (d.debt().signum() > 0) debtBar.getChildren().get(1).getStyleClass().add("text-red");
        VBox contractsCard = Ui.card(Ui.cardHeader("Договоры клиента",
                Ui.primary("+ Добавить договор", () -> ContractFormDialog.open(c, null, this::reloadPage))), t, debtBar);
        VBox.setVgrow(t, Priority.ALWAYS);
        HBox.setHgrow(contractsCard, Priority.ALWAYS);
        contractsCard.setPadding(new Insets(16));

        HBox body = new HBox(14, left, contractsCard);
        return new VBox(12, crumbs, body);
    }

    private void openRating(ClientDto c) { App.shell().navigate(new RatingDetailsView(c.id(), c.name())); }

    private void reloadPage() { App.shell().navigate(new ClientCardView(clientId)); }

    private void confirmDelete(ClientDto c) {
        Modal.confirm("Удаление клиента", "Удалить клиента «" + c.name() + "»? Клиента с договорами удалить нельзя.",
                "Удалить", true, () -> Async.act(() -> Api.deleteClient(c.id()), () -> {
                    Toast.info("Клиент удалён.");
                    App.shell().navigate(new ClientsView());
                }, Toast::error));
    }

    private void confirmDeleteContract(ContractDto k) {
        Modal.confirm("Удаление договора", "Удалить договор «" + k.number() + "»? Договор со сделками удалить нельзя.",
                "Удалить", true, () -> Async.act(() -> Api.deleteContract(k.id()), () -> {
                    Toast.info("Договор удалён.");
                    reloadPage();
                }, Toast::error));
    }
}
