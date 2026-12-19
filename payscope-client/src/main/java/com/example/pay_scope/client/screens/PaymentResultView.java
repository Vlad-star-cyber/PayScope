package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Экран «Результат регистрации платежа»: итоги пересчёта, выполненного сервером (UC-07 – UC-10). */
public final class PaymentResultView extends View {
    private final PaymentResultDto result;
    private final InvoiceDto invoice;
    private final BigDecimal amount;
    private final LocalDate date;

    public PaymentResultView(PaymentResultDto result, InvoiceDto invoice, BigDecimal amount, LocalDate date) {
        this.result = result;
        this.invoice = invoice;
        this.amount = amount;
        this.date = date;
    }

    @Override public String title() { return "Результат регистрации платежа"; }
    @Override public String navKey() { return "payments"; }

    @Override
    public Node build() {
        PaymentResultDto r = result;
        Label ok = Ui.label("✔ Платёж зарегистрирован", "ok-banner-title");
        Label info = Ui.label("Счёт " + Fmt.invoiceNo(invoice.id()) + " · " + invoice.clientName() + " · "
                + Fmt.byn(amount) + " · " + Fmt.date(date), "td-bold");
        HBox banner = new HBox(ok, Ui.spacer(), info);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("ok-banner");

        Integer delay = r.delayDays();
        Label delayLabel = Ui.label(r.paidDate() == null ? "—" : Fmt.delayText(delay), "kpi-value");
        delayLabel.setStyle("-fx-font-size:18px;");
        if (delay != null) delayLabel.getStyleClass().add(delay > 0 ? "text-red" : "text-green");
        Label balance = Ui.label(Fmt.byn(r.balance()), "kpi-value");
        balance.setStyle("-fx-font-size:18px;");
        Label paid = Ui.label(Fmt.date(r.paidDate()), "kpi-value");
        paid.setStyle("-fx-font-size:18px;");

        HBox kv = Ui.equalRow(14, Ui.keyValue("Остаток задолженности", balance),
                Ui.keyValue("Статус счёта", Ui.statusBadge(r.invoiceStatus(), null)),
                Ui.keyValue("Дата полного погашения", paid), Ui.keyValue("Задержка оплаты", delayLabel));

        VBox ratingBox = new VBox(6);
        if (r.ratingChange() != null) {
            RatingChange rc = r.ratingChange();
            ratingBox.getChildren().addAll(Ui.label("Рейтинг клиента обновлён (счёт оплачен полностью)", "td-bold"),
                    Ui.row(10, Ui.muted("Было: " + (rc.previousScore() == null ? "—" : rc.previousScore()) + " → стало:"),
                            Ui.scoreBadge(rc.newScore(), rc.category()),
                            Ui.muted("Расчёт от " + Fmt.date(LocalDate.now(Fmt.ZONE)) + " добавлен в историю")));
        } else {
            ratingBox.getChildren().add(Ui.muted("Рейтинг клиента не обновлялся: он пересчитывается только при полной оплате счёта."));
        }
        Region sep = new Region();
        sep.setStyle("-fx-background-color:#EEF1F6; -fx-min-height:1; -fx-pref-height:1; -fx-max-height:1;");
        VBox processing = Ui.card(Ui.cardTitle("Результат обработки"), kv, sep, ratingBox);

        VBox notif = Ui.card(Ui.cardTitle("Уведомление клиенту"));
        if (r.notificationCreated()) {
            Label text = Ui.muted("Сформировано: «Платёж " + Fmt.byn(amount) + " зарегистрирован. Счёт "
                    + Fmt.invoiceNo(invoice.id()) + " — " + Refs.statusName(r.invoiceStatus()) + ", остаток "
                    + Fmt.money(r.balance()) + "».");
            text.setWrapText(true);
            notif.getChildren().add(text);
        } else {
            notif.getChildren().add(Ui.muted("Уведомление не формировалось."));
        }

        HBox buttons = Ui.row(10, Ui.primary("+ Новый платёж", () -> App.shell().navigate(new NewPaymentView(null, null))),
                Ui.secondary("Открыть счёт", () -> App.shell().navigate(new InvoiceCardView(invoice.id()))));
        return new VBox(14, banner, processing, notif, buttons);
    }
}
