package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/** Экран «Задолженность и статусы счетов» (UC-12). */
public final class DebtView extends View {
    private static final int SIZE = 10;

    private record Data(InvoiceListDto list, long overdue) {}

    private final ComboBox<Choice<ClientDto>> client = Ui.choices("Клиент: все", java.util.List.of(), ClientDto::name);
    private final ComboBox<Choice<Ref>> status = Ui.choices("Статус: все", Refs.statuses(), Ref::name);
    private final DatePicker from = Ui.datePicker("Срок с", null);
    private final DatePicker to = Ui.datePicker("по", null);
    private final VBox host = new VBox(12);
    private int page;

    public DebtView(String initialStatus) {
        if (initialStatus != null) {
            for (Choice<Ref> c : status.getItems()) {
                if (c.value() != null && c.value().code().equals(initialStatus)) status.getSelectionModel().select(c);
            }
        }
    }

    @Override public String title() { return "Задолженность и статусы счетов"; }
    @Override public String navKey() { return "debt"; }

    @Override
    public Node build() {
        Button apply = Ui.primary("Применить", () -> { page = 0; reload(); });
        Button reset = Ui.secondary("Сбросить", () -> {
            client.getSelectionModel().selectFirst();
            status.getSelectionModel().selectFirst();
            from.setValue(null);
            to.setValue(null);
            page = 0;
            reload();
        });
        HBox bar = Ui.filterBar(client, status, from, to, Ui.spacer(), apply, reset);
        Async.run(Api::allClients, list -> Ui.addChoices(client, list, ClientDto::name), t -> { });
        reload();
        return new VBox(14, bar, host);
    }

    private void reload() {
        String clientId = Ui.value(client) == null ? null : Ui.value(client).id();
        String st = Ui.value(status) == null ? null : Ui.value(status).code();
        LocalDate f = from.getValue();
        LocalDate t = to.getValue();
        load(host, () -> {
            InvoiceListDto l = Api.invoices(clientId, st, f, t, page, SIZE);
            long overdue = st == null ? Api.invoices(clientId, "OVERDUE", f, t, 0, 1).page().totalElements()
                    : "OVERDUE".equals(st) ? l.page().totalElements() : 0;
            return new Data(l, overdue);
        }, this::render);
    }

    private Node render(Data d) {
        PageDto<InvoiceDto> pg = d.list().page();
        Label debt = Ui.label(Fmt.byn(d.list().totalDebt()), "td-bold", "text-red");
        HBox summary = new HBox(Ui.muted("Итого задолженность по выборке:  "), debt, Ui.spacer(),
                Ui.muted("Счетов в выборке: " + pg.totalElements() + " · просрочено: " + d.overdue()));
        summary.setAlignment(Pos.CENTER_LEFT);
        summary.getStyleClass().add("summary-bar");

        DataTable t = new DataTable(Col.left("Счёт", 1), Col.left("Клиент", 2.2), Col.right("Сумма", 1.1),
                Col.right("Оплачено", 1.1), Col.right("Остаток", 1.1), Col.left("Срок оплаты", 1.1),
                Col.left("Статус", 1.4), Col.right("Задержка, дн.", 1), Col.left("", 0.8));
        for (InvoiceDto i : pg.content()) {
            t.addRow(new Object[]{DataTable.bold(Fmt.invoiceNo(i.id())), i.clientName(), Fmt.money(i.amount()),
                            Fmt.money(i.paidAmount()), Fmt.money(i.balance()), Fmt.date(i.dueDate()),
                            Ui.statusBadge(i.status(), i.statusName()), Fmt.days(i.delayDays()),
                            Ui.link("Открыть", () -> App.shell().navigate(new InvoiceCardView(i.id())))},
                    () -> App.shell().navigate(new InvoiceCardView(i.id())));
        }
        if (pg.content().isEmpty()) t.showEmpty("Данные не найдены");
        Pager pager = new Pager(p -> { page = p; reload(); });
        pager.update(pg.totalElements(), pg.number(), pg.size(), pg.content().size());
        VBox card = new VBox(t, pager);
        card.getStyleClass().add("table-card");
        return new VBox(12, summary, card);
    }
}
