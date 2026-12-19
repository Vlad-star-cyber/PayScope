package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

/** Экран «История моих платежей» (UC-16). */
public final class MyPaymentsView extends View {
    private final DatePicker from = Ui.datePicker("С", null);
    private final DatePicker to = Ui.datePicker("По", null);
    private final ComboBox<Choice<InvoiceDto>> invoice = Ui.choices("Счёт: все", List.of(), i -> Fmt.invoiceNo(i.id()));
    private final VBox host = new VBox();

    @Override public String title() { return "История моих платежей"; }
    @Override public String navKey() { return "myPayments"; }

    @Override
    public Node build() {
        HBox bar = Ui.filterBar(from, to, invoice, Ui.spacer(), Ui.primary("Применить", this::reload));
        Async.run(() -> Api.invoices(null, null, null, null, 0, 100).page().content(),
                list -> Ui.addChoices(invoice, list, i -> Fmt.invoiceNo(i.id())), t -> { });
        reload();
        return new VBox(14, bar, host);
    }

    private void reload() {
        InvoiceDto inv = Ui.value(invoice);
        load(host, () -> {
            List<PaymentDto> all = Api.allPayments(from.getValue(), to.getValue());
            return inv == null ? all : all.stream().filter(p -> p.invoiceId().equals(inv.id())).toList();
        }, list -> {
            DataTable t = new DataTable(Col.left("Дата платежа", 1.2), Col.left("Счёт", 1.2), Col.right("Сумма, BYN", 1.2));
            BigDecimal sum = BigDecimal.ZERO;
            for (PaymentDto p : list) {
                sum = sum.add(p.amount());
                t.addRow(new Object[]{Fmt.date(p.paymentDate()), Fmt.invoiceNo(p.invoiceId()), Fmt.money(p.amount())}, null);
            }
            if (list.isEmpty()) t.showEmpty("Платежей нет");
            HBox total = new HBox(Ui.spacer(), Ui.label("Итого: " + Fmt.byn(sum), "td-bold"));
            total.setAlignment(Pos.CENTER_RIGHT);
            total.getStyleClass().add("summary-bar-gray");
            VBox card = new VBox(t, total);
            card.getStyleClass().add("table-card");
            return card;
        });
    }
}
