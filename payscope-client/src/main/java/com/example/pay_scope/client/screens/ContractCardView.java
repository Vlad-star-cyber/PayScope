package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Crumb;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

/** Экран «Карточка договора»: сделки договора и счета по выбранной сделке (UC-05, UC-06). */
public final class ContractCardView extends View {

    private record Data(ContractDto contract, ClientDto client, List<DealWithInvoices> deals) {}

    private final String contractId;
    private final String selectDealId;

    public ContractCardView(String contractId) { this(contractId, null); }

    public ContractCardView(String contractId, String selectDealId) {
        this.contractId = contractId;
        this.selectDealId = selectDealId;
    }

    @Override public String title() { return "Карточка договора"; }
    @Override public String navKey() { return "clients"; }

    @Override
    public Node build() {
        VBox root = new VBox(14);
        load(root, () -> {
            ContractDto c = Api.contract(contractId);
            return new Data(c, Api.client(c.clientId()), Api.dealsWithInvoices(contractId));
        }, this::render);
        return root;
    }

    private Node render(Data d) {
        ContractDto c = d.contract();
        ClientDto client = d.client();
        HBox crumbs = Ui.breadcrumb(new Crumb("Клиенты", () -> App.shell().navigate(new ClientsView())),
                new Crumb(client.name(), () -> App.shell().navigate(new ClientCardView(client.id()))),
                new Crumb(c.number(), null));

        BigDecimal debt = d.deals().stream().flatMap(x -> x.invoices().stream())
                .map(InvoiceDto::balance).reduce(BigDecimal.ZERO, BigDecimal::add);
        Label debtLabel = Ui.label(Fmt.byn(debt), "kv-value");
        if (debt.signum() > 0) debtLabel.getStyleClass().add("text-red");
        VBox info = Ui.card(Ui.equalRow(14,
                Ui.keyValue("Клиент", client.name()), Ui.keyValue("Договор", c.number()),
                Ui.keyValue("Дата договора", Fmt.date(c.date())),
                Ui.keyValue("Способ оплаты", Ui.methodBadge(c.paymentMethod())),
                Ui.keyValue("Задолженность", debtLabel)));

        VBox invoicesHost = new VBox();
        DataTable dealsTable = new DataTable(Col.left("Дата", 1), Col.left("Описание сделки", 3.4),
                Col.center("Счетов", 0.8), Col.right("Сумма счетов, BYN", 1.5), Col.left("Действия", 1.5));
        DealWithInvoices[] selected = new DealWithInvoices[1];
        Region[] selectedRow = new Region[1];

        Runnable[] showInvoices = new Runnable[1];
        showInvoices[0] = () -> {
            DealWithInvoices sel = selected[0];
            Node add = Ui.primary("+ Выставить счёт", () -> {
                if (sel == null) Toast.info("Сначала зарегистрируйте сделку.");
                else InvoiceFormDialog.open(sel.deal(), () -> App.shell().navigate(new ContractCardView(contractId, sel.deal().id())));
            });
            DataTable t = new DataTable(Col.left("№ счёта", 1), Col.left("Выставлен", 1.1), Col.left("Срок оплаты", 1.1),
                    Col.right("Сумма", 1), Col.right("Оплачено", 1), Col.right("Остаток", 1), Col.left("Статус", 1.5),
                    Col.left("Действия", 1.2));
            if (sel == null || sel.invoices().isEmpty()) {
                t.showEmpty(sel == null ? "Выберите сделку" : "По сделке счета ещё не выставлены");
            } else {
                for (InvoiceDto i : sel.invoices()) {
                    t.addRow(new Object[]{DataTable.bold(Fmt.invoiceNo(i.id())), Fmt.date(i.issueDate()),
                                    Fmt.date(i.dueDate()), Fmt.money(i.amount()), Fmt.money(i.paidAmount()),
                                    Fmt.money(i.balance()), Ui.statusBadge(i.status(), i.statusName()),
                                    Ui.link("Открыть счёт", () -> App.shell().navigate(new InvoiceCardView(i.id())))},
                            () -> App.shell().navigate(new InvoiceCardView(i.id())));
                }
            }
            VBox card = new VBox(headerPad(Ui.cardHeader("Счета по выбранной сделке", add)), t);
            card.getStyleClass().add("table-card");
            invoicesHost.getChildren().setAll(card);
        };

        for (DealWithInvoices dw : d.deals()) {
            DealDto deal = dw.deal();
            BigDecimal sum = dw.invoices().stream().map(InvoiceDto::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            Region row = dealsTable.addRow(new Object[]{Fmt.date(deal.date()), deal.description(),
                            String.valueOf(dw.invoices().size()), Fmt.money(sum),
                            Ui.actions(Ui.link("Изменить", () -> DealFormDialog.open(c, client.name(), deal,
                                            x -> App.shell().navigate(new ContractCardView(contractId, deal.id())))),
                                    Ui.link("Удалить", () -> confirmDeleteDeal(deal)))},
                    null);
            row.getStyleClass().add("clickable");
            row.setOnMouseClicked(e -> {
                selected[0] = dw;
                dealsTable.select(row);
                showInvoices[0].run();
            });
            if (selected[0] == null && (selectDealId == null || selectDealId.equals(deal.id()))) {
                selected[0] = dw;
                selectedRow[0] = row;
            }
        }
        if (selected[0] == null && !d.deals().isEmpty()) {
            selected[0] = d.deals().get(0);
        }
        if (d.deals().isEmpty()) dealsTable.showEmpty("Сделок по договору нет");
        dealsTable.select(selectedRow[0]);
        showInvoices[0].run();

        VBox dealsCard = new VBox(headerPad(Ui.cardHeader("Сделки по договору",
                Ui.primary("+ Добавить сделку", () -> DealFormDialog.open(c, client.name(), null,
                        x -> App.shell().navigate(new ContractCardView(contractId, x.id())))))), dealsTable);
        dealsCard.getStyleClass().add("table-card");
        return new VBox(12, crumbs, info, dealsCard, invoicesHost);
    }

    private static Node headerPad(HBox h) {
        h.setStyle("-fx-padding: 12 16;");
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private void confirmDeleteDeal(DealDto deal) {
        Modal.confirm("Удаление сделки", "Удалить сделку от " + Fmt.date(deal.date()) + "? Сделку со счетами удалить нельзя.",
                "Удалить", true, () -> Async.act(() -> Api.deleteDeal(deal.id()), () -> {
                    Toast.info("Сделка удалена.");
                    App.shell().navigate(new ContractCardView(contractId));
                }, Toast::error));
    }
}
