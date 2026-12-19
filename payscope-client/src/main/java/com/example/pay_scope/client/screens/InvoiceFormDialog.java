package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.DealDto;
import com.example.pay_scope.client.ui.*;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Форма «Выставить счёт» (UC-06). */
public final class InvoiceFormDialog {
    private InvoiceFormDialog() {}

    public static void open(DealDto deal, Runnable onSaved) {
        TextField dealField = new TextField(Fmt.date(deal.date()) + " · " + deal.description());
        dealField.setDisable(true);
        TextField amount = new TextField();
        amount.setPromptText("0,00");
        DatePicker issue = Ui.datePicker("дд.мм.гггг", LocalDate.now(Fmt.ZONE));
        DatePicker due = Ui.datePicker("дд.мм.гггг", null);

        Form form = new Form();
        Field fAmount = form.add("amount", new Field("Сумма обязательства, BYN *", amount));
        Field fIssue = form.add("issueDate", new Field("Дата выставления *", issue));
        Field fDue = form.add("dueDate", new Field("Срок оплаты *", due));
        VBox body = new VBox(14, new Field("Сделка", dealField).box,
                Ui.equalRow(14, fAmount.box, fIssue.box), Ui.equalRow(14, new VBox(), fDue.box), form.general());

        Modal[] h = new Modal[1];
        Button save = Ui.primary("Выставить", () -> { });
        save.setOnAction(e -> {
            form.clearErrors();
            BigDecimal value;
            try {
                value = Fmt.parseMoney(amount.getText());
            } catch (NumberFormatException ex) {
                fAmount.error("Укажите сумму числом, например 18 000,00.");
                return;
            }
            if (value == null) { fAmount.error("Поле «Сумма обязательства» обязательно для заполнения."); return; }
            if (issue.getValue() == null) { fIssue.error("Укажите дату выставления."); return; }
            if (due.getValue() == null) { fDue.error("Укажите срок оплаты."); return; }
            if (due.getValue().isBefore(issue.getValue())) { fDue.error("Срок не может быть раньше даты выставления"); return; }
            save.setDisable(true);
            Async.run(() -> Api.issueInvoice(deal.id(), value, issue.getValue(), due.getValue()), inv -> {
                h[0].close();
                Toast.info("Счёт выставлен.");
                onSaved.run();
            }, t -> {
                save.setDisable(false);
                form.apply(t);
            });
        });
        h[0] = Modal.open("Выставить счёт", 560, body, Modal.cancelButton(h), save);
    }
}
