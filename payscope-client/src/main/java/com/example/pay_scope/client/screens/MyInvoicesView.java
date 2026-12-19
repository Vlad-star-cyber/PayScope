package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.api.Session;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Экран «Мои договоры и счета» (UC-15): только просмотр собственных данных. */
public final class MyInvoicesView extends View {

    private record Row(InvoiceDto invoice, ContractDto contract) {}

    private final ComboBox<Choice<ContractDto>> contract = Ui.choices("Договор: все", List.of(), ContractDto::number);
    private final ComboBox<Choice<Ref>> status = Ui.choices("Статус: все", Refs.statuses(), Ref::name);
    private final VBox host = new VBox();
    private final VBox details = Ui.card(Ui.cardTitle("Детали счёта"), Ui.muted("Выберите счёт в списке"));
    private List<Row> rows = List.of();
    private DataTable table;
    private String selectedId;

    @Override public String title() { return "Мои договоры и счета"; }
    @Override public String navKey() { return "myInvoices"; }

    @Override
    public Node build() {
        contract.valueProperty().addListener((o, a, b) -> refresh());
        status.valueProperty().addListener((o, a, b) -> refresh());
        HBox bar = Ui.filterBar(contract, status);
        details.setPrefWidth(320);
        details.setMinWidth(300);
        details.setMaxWidth(340);
        details.setPadding(new Insets(16));
        load(host, () -> {
            List<Row> list = new ArrayList<>();
            List<ContractDto> contracts = Api.contracts(null);
            for (ContractDto c : contracts) {
                for (DealWithInvoices dw : Api.dealsWithInvoices(c.id())) {
                    for (InvoiceDto i : dw.invoices()) list.add(new Row(i, c));
                }
            }
            list.sort(Comparator.comparing((Row r) -> r.invoice().issueDate()).reversed());
            return new Object[]{contracts, list};
        }, data -> {
            @SuppressWarnings("unchecked") List<ContractDto> contracts = (List<ContractDto>) ((Object[]) data)[0];
            @SuppressWarnings("unchecked") List<Row> list = (List<Row>) ((Object[]) data)[1];
            rows = list;
            Ui.addChoices(contract, contracts, ContractDto::number);
            if (!list.isEmpty()) Session.displayName().set(list.get(0).invoice().clientName());
            table = new DataTable(Col.left("Счёт", 1), Col.left("Договор", 1.2), Col.right("Сумма", 1.1),
                    Col.left("Срок оплаты", 1.2), Col.right("Остаток", 1.1), Col.left("Статус", 1.5));
            VBox card = new VBox(table);
            card.getStyleClass().add("table-card");
            HBox.setHgrow(card, Priority.ALWAYS);
            refresh();
            HBox split = new HBox(14, card, details);
            return split;
        });
        return new VBox(14, bar, host);
    }

    private void refresh() {
        if (table == null) return;
        ContractDto c = Ui.value(contract);
        Ref st = Ui.value(status);
        table.clear();
        List<Row> filtered = rows.stream()
                .filter(r -> c == null || r.contract().id().equals(c.id()))
                .filter(r -> st == null || st.code().equals(r.invoice().status())).toList();
        if (filtered.isEmpty()) table.showEmpty("Счетов нет");
        for (Row r : filtered) {
            InvoiceDto i = r.invoice();
            Region row = table.addRow(new Object[]{DataTable.bold(Fmt.invoiceNo(i.id())), r.contract().number(),
                    Fmt.money(i.amount()), Fmt.date(i.dueDate()), Fmt.money(i.balance()),
                    Ui.statusBadge(i.status(), i.statusName())}, null);
            row.getStyleClass().add("clickable");
            row.setOnMouseClicked(e -> {
                selectedId = i.id();
                table.select(row);
                showDetails(r);
            });
            if (i.id().equals(selectedId)) table.select(row);
        }
    }

    private void showDetails(Row r) {
        InvoiceDto i = r.invoice();
        details.getChildren().setAll(Ui.cardTitle("Детали счёта " + Fmt.invoiceNo(i.id())), Ui.spinner());
        Async.run(() -> Api.invoiceCard(i.id()), card -> {
            if (disposed() || !i.id().equals(selectedId)) return;
            InvoiceDto v = card.invoice();
            VBox pays = new VBox(6);
            for (PaymentDto p : card.payments()) {
                HBox line = new HBox(Ui.label(Fmt.date(p.paymentDate()), "td"), Ui.spacer(), Ui.label(Fmt.money(p.amount()), "td"));
                pays.getChildren().add(line);
            }
            if (card.payments().isEmpty()) pays.getChildren().add(Ui.muted("Платежей нет"));
            details.getChildren().setAll(Ui.cardTitle("Детали счёта " + Fmt.invoiceNo(v.id())),
                    Ui.keyValue("Договор", r.contract().number()),
                    Ui.keyValue("Сумма обязательства", Fmt.byn(v.amount())),
                    Ui.keyValue("Оплачено", Fmt.byn(v.paidAmount())),
                    Ui.keyValue("Остаток", Fmt.byn(v.balance())),
                    Ui.keyValue("Срок оплаты", Fmt.date(v.dueDate())),
                    Ui.statusBadge(v.status(), v.statusName()),
                    Ui.label("Платежи по счёту", "td-bold"), pays);
        }, t -> details.getChildren().setAll(Ui.errorPanel(t, () -> showDetails(r))));
    }
}
