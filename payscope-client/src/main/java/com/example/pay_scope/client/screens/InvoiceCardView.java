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
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Экран «Карточка счёта»: показатели, сведения, история платежей (UC-12, FR-30). */
public final class InvoiceCardView extends View {

    private record Data(InvoiceCardDto card, String contractNumber, String dealDescription) {}

    private final String invoiceId;

    public InvoiceCardView(String invoiceId) { this.invoiceId = invoiceId; }

    @Override public String title() { return "Карточка счёта"; }
    @Override public String navKey() { return "debt"; }

    @Override
    public Node build() {
        VBox root = new VBox(14);
        load(root, () -> {
            InvoiceCardDto card = Api.invoiceCard(invoiceId);
            InvoiceDto inv = card.invoice();
            String contractNo = null;
            String deal = null;
            try {
                outer:
                for (ContractDto c : Api.contracts(inv.clientId())) {
                    for (DealWithInvoices dw : Api.dealsWithInvoices(c.id())) {
                        if (dw.deal().id().equals(inv.dealId())) {
                            contractNo = c.number();
                            deal = dw.deal().description();
                            break outer;
                        }
                    }
                }
            } catch (RuntimeException ignored) { }
            return new Data(card, contractNo, deal);
        }, this::render);
        return root;
    }

    private Node render(Data d) {
        InvoiceDto i = d.card().invoice();
        HBox crumbs = Ui.breadcrumb(new Crumb("Задолженность", () -> App.shell().navigate(new DebtView(null))),
                new Crumb("Счёт " + Fmt.invoiceNo(i.id()), null));

        String delay = i.delayDays() == null ? "— (срок до " + Fmt.date(i.dueDate()) + ")" : Fmt.delayText(i.delayDays());
        String delayStyle = i.delayDays() == null ? null : i.delayDays() > 0 ? "text-red" : "text-green";
        HBox kpis = Ui.equalRow(14,
                Ui.kpi("Сумма обязательства", Fmt.byn(i.amount()), null, null),
                Ui.kpi("Оплачено", Fmt.byn(i.paidAmount()), null, "text-green"),
                Ui.kpi("Остаток", Fmt.byn(i.balance()), null, "text-red"),
                Ui.kpi("Задержка", delay, null, delayStyle));
        for (Node n : kpis.getChildren()) {
            if (n instanceof VBox v && v.getChildren().size() > 1 && v.getChildren().get(1) instanceof Label l
                    && l.getText().length() > 18) l.setStyle("-fx-font-size: 16px;");
        }

        double ratio = i.amount().signum() == 0 ? 0 : i.paidAmount().divide(i.amount(), 4, RoundingMode.HALF_UP).doubleValue();
        long pct = Math.round(ratio * 100);
        String color = switch (i.status()) {
            case "PAID" -> "#1E9E5A";
            case "OVERDUE" -> "#D64545";
            case "PARTIALLY_PAID" -> "#D98A00";
            default -> "#2F6FED";
        };
        HBox infoRow = Ui.equalRow(14,
                Ui.keyValue("Клиент", i.clientName()), Ui.keyValue("Договор", d.contractNumber()),
                Ui.keyValue("Сделка", d.dealDescription()), Ui.keyValue("Выставлен", Fmt.date(i.issueDate())),
                Ui.keyValue("Срок оплаты", Fmt.date(i.dueDate())));
        VBox details = Ui.card(Ui.cardHeader("Сведения о счёте", Ui.statusBadge(i.status(), i.statusName())), infoRow,
                Ui.muted("Погашено " + pct + " %"), Ui.progress(ratio, color));

        DataTable t = new DataTable(Col.left("Дата платежа", 1.2), Col.right("Сумма, BYN", 1.2),
                Col.left("Номер операции банка", 1.8), Col.left("Внесён в систему", 1.5));
        for (PaymentDto p : d.card().payments()) {
            t.addRow(new Object[]{Fmt.date(p.paymentDate()), Fmt.money(p.amount()), p.bankOperationNumber(),
                    Fmt.dateTime(p.createdAt())}, null);
        }
        if (d.card().payments().isEmpty()) t.showEmpty("Платежей по счёту нет");
        javafx.scene.control.Button add = Ui.primary("+ Зарегистрировать платёж",
                () -> App.shell().navigate(new NewPaymentView(i.clientId(), i.id())));
        add.setDisable(i.balance().signum() <= 0);
        HBox head = Ui.cardHeader("История платежей по счёту", add);
        head.setStyle("-fx-padding: 12 16;");
        head.setAlignment(Pos.CENTER_LEFT);
        VBox history = new VBox(head, t);
        history.getStyleClass().add("table-card");
        return new VBox(12, crumbs, kpis, details, history);
    }
}
