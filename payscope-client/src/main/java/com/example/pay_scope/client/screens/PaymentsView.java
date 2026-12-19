package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Экран «Платежи»: список платежей, принятых в учёт, с фильтрами (UC-07). */
public final class PaymentsView extends View {
    private static final int SIZE = 10;

    private final ComboBox<Choice<ClientDto>> client = Ui.choices("Клиент: все", List.of(), ClientDto::name);
    private final DatePicker from = Ui.datePicker("С", null);
    private final DatePicker to = Ui.datePicker("По", null);
    private final VBox host = new VBox();
    private int page;

    @Override public String title() { return "Платежи"; }
    @Override public String navKey() { return "payments"; }

    @Override
    public Node build() {
        HBox bar = Ui.filterBar(client, from, to, Ui.spacer(),
                Ui.primary("Применить", () -> { page = 0; reload(); }),
                Ui.secondary("Сбросить", () -> {
                    client.getSelectionModel().selectFirst();
                    from.setValue(null);
                    to.setValue(null);
                    page = 0;
                    reload();
                }),
                Ui.primary("+ Платёж", () -> App.shell().navigate(new NewPaymentView(null, null))));
        Async.run(Api::allClients, list -> Ui.addChoices(client, list, ClientDto::name), t -> { });
        reload();
        return new VBox(14, bar, host);
    }

    private void reload() {
        String clientId = Ui.value(client) == null ? null : Ui.value(client).id();
        load(host, () -> Api.payments(clientId, null, from.getValue(), to.getValue(), page, SIZE), pg -> {
            DataTable t = new DataTable(Col.left("Дата", 1), Col.left("Клиент", 2.2), Col.left("Счёт", 1),
                    Col.right("Сумма, BYN", 1.2), Col.left("Номер операции банка", 1.8), Col.left("Внесён в систему", 1.5));
            for (PaymentDto p : pg.content()) {
                t.addRow(new Object[]{Fmt.date(p.paymentDate()), p.clientName(), DataTable.bold(Fmt.invoiceNo(p.invoiceId())),
                                Fmt.money(p.amount()), p.bankOperationNumber(), Fmt.dateTime(p.createdAt())},
                        () -> App.shell().navigate(new InvoiceCardView(p.invoiceId())));
            }
            if (pg.content().isEmpty()) t.showEmpty("Платежей нет");
            Pager pager = new Pager(n -> { page = n; reload(); });
            pager.update(pg.totalElements(), pg.number(), pg.size(), pg.content().size());
            VBox card = new VBox(t, pager);
            card.getStyleClass().add("table-card");
            return card;
        });
    }
}
