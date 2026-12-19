package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Экран «Новый платёж» (UC-07, UC-08). Проверки выполняет сервер; панель показывает, на какой проверке остановилась цепочка.
 * Номер операции банка и результат платежа обязательны для сервера, поэтому добавлены в форму.
 */
public final class NewPaymentView extends View {
    private static final String[] CHECKS = {
            "Платёж проведён банком",
            "Клиент и счёт существуют",
            "Счёт принадлежит выбранному клиенту",
            "Сумма положительна и не превышает остаток",
            "Дата задана и не позже текущей",
            "Дубликат платежа не найден"};

    private final String preClientId;
    private final String preInvoiceId;

    private final ComboBox<ClientDto> client = new ComboBox<>();
    private final ComboBox<InvoiceDto> invoice = new ComboBox<>();
    private final TextField amount = new TextField();
    private final DatePicker date = Ui.datePicker("дд.мм.гггг", LocalDate.now(Fmt.ZONE));
    private final TextField bankOp = new TextField();
    private final ComboBox<Ref> bankResult = new ComboBox<>();
    private final Form form = new Form();
    private final Field fClient = form.add("clientId", new Field("Клиент *", client));
    private final Field fInvoice = form.add("invoiceId", new Field("Счёт *", invoice));
    private final Field fAmount = form.add("amount", new Field("Сумма платежа, BYN *", amount));
    private final Field fDate = form.add("paymentDate", new Field("Дата платежа *", date));
    private final Field fBankOp = form.add("bankOperationNumber", new Field("Номер операции банка *", bankOp));
    private final Field fResult = form.add("bankResult", new Field("Результат платежа *", bankResult));
    private final Label[] checkIcons = new Label[CHECKS.length];
    private final Label[] checkTexts = new Label[CHECKS.length];
    private final VBox rejectBox = new VBox(6);
    private final VBox infoHost = new VBox();
    private final Button submit = Ui.primary("Зарегистрировать", this::submit);

    public NewPaymentView(String preClientId, String preInvoiceId) {
        this.preClientId = preClientId;
        this.preInvoiceId = preInvoiceId;
    }

    @Override public String title() { return "Новый платёж"; }
    @Override public String navKey() { return "payments"; }

    @Override
    public Node build() {
        client.setPromptText("Выберите клиента");
        invoice.setPromptText("Сначала выберите клиента");
        invoice.setConverter(new StringConverter<>() {
            @Override public String toString(InvoiceDto i) {
                return i == null ? "" : Fmt.invoiceNo(i.id()) + " · остаток " + Fmt.byn(i.balance());
            }
            @Override public InvoiceDto fromString(String s) { return null; }
        });
        amount.setPromptText("0,00");
        bankOp.setPromptText("Номер из выписки банка");
        bankResult.getItems().addAll(Refs.bankResults());
        Refs.bankResults().stream().filter(r -> r.code().equals("PROCESSED")).findFirst()
                .ifPresent(bankResult.getSelectionModel()::select);

        client.valueProperty().addListener((o, a, c) -> loadInvoices(c));
        invoice.valueProperty().addListener((o, a, i) -> showInfo(i));

        HBox buttons = Ui.row(10, submit, Ui.secondary("Отмена", () -> App.shell().navigate(new PaymentsView())));
        VBox formCard = Ui.card(Ui.cardTitle("Регистрация платежа"), fClient.box, fInvoice.box,
                Ui.equalRow(14, fAmount.box, fDate.box), Ui.equalRow(14, fBankOp.box, fResult.box),
                form.general(), buttons);

        VBox checks = new VBox(14);
        for (int i = 0; i < CHECKS.length; i++) {
            checkIcons[i] = new Label("•");
            checkIcons[i].setAlignment(Pos.CENTER);
            checkTexts[i] = new Label(CHECKS[i]);
            HBox row = Ui.row(12, checkIcons[i], checkTexts[i]);
            checks.getChildren().add(row);
        }
        rejectBox.getStyleClass().add("reject-box");
        rejectBox.setVisible(false);
        rejectBox.setManaged(false);
        VBox checkCard = Ui.card(Ui.cardTitle("Проверка платежа"), checks, rejectBox);
        setChecks(-1);

        HBox top = new HBox(14, formCard, checkCard);
        HBox.setHgrow(formCard, Priority.ALWAYS);
        HBox.setHgrow(checkCard, Priority.ALWAYS);
        formCard.setPrefWidth(10);
        checkCard.setPrefWidth(10);

        Async.run(Api::allClients, list -> {
            if (disposed()) return;
            client.getItems().setAll(list);
            if (preClientId != null) {
                list.stream().filter(c -> c.id().equals(preClientId)).findFirst().ifPresent(client::setValue);
            }
        }, t -> Toast.error(t));
        return new VBox(14, top, infoHost);
    }

    private void loadInvoices(ClientDto c) {
        invoice.getItems().clear();
        invoice.setValue(null);
        showInfo(null);
        if (c == null) return;
        Async.run(() -> Api.invoices(c.id(), null, null, null, 0, 100).page().content(), list -> {
            if (disposed() || client.getValue() != c) return;
            List<InvoiceDto> open = list.stream().filter(i -> i.balance().signum() > 0).toList();
            invoice.getItems().setAll(open);
            invoice.setPromptText(open.isEmpty() ? "У клиента нет счетов с остатком" : "Выберите счёт");
            if (preInvoiceId != null) open.stream().filter(i -> i.id().equals(preInvoiceId)).findFirst().ifPresent(invoice::setValue);
        }, Toast::error);
    }

    private void showInfo(InvoiceDto i) {
        if (i == null) {
            infoHost.getChildren().clear();
            return;
        }
        Async.run(() -> Api.invoiceCard(i.id()), card -> {
            if (disposed() || invoice.getValue() == null || !invoice.getValue().id().equals(i.id())) return;
            InvoiceDto v = card.invoice();
            HBox kv = Ui.equalRow(14, Ui.keyValue("Сумма обязательства", Fmt.byn(v.amount())),
                    Ui.keyValue("Оплачено", Fmt.byn(v.paidAmount())), Ui.keyValue("Остаток", Fmt.byn(v.balance())),
                    Ui.keyValue("Срок оплаты", Fmt.date(v.dueDate())),
                    Ui.keyValue("Статус", Ui.statusBadge(v.status(), v.statusName())));
            StringBuilder sb = new StringBuilder("Платежи по счёту: ");
            if (card.payments().isEmpty()) sb.append("нет");
            for (int k = 0; k < card.payments().size(); k++) {
                PaymentDto p = card.payments().get(k);
                if (k > 0) sb.append("; ");
                sb.append(Fmt.date(p.paymentDate())).append(" — ").append(Fmt.money(p.amount()));
            }
            Label pays = Ui.muted(sb.toString());
            pays.setWrapText(true);
            infoHost.getChildren().setAll(Ui.card(Ui.cardTitle("Сведения по счёту " + Fmt.invoiceNo(v.id())), kv, pays));
        }, t -> { });
    }

    private void submit() {
        form.clearErrors();
        setChecks(-1);
        rejectBox.setVisible(false);
        rejectBox.setManaged(false);
        InvoiceDto inv = invoice.getValue();
        if (inv == null) { fInvoice.error("Выберите счёт, по которому поступил платёж."); return; }
        BigDecimal value;
        try {
            value = Fmt.parseMoney(amount.getText());
        } catch (NumberFormatException e) {
            fAmount.error("Укажите сумму числом, например 12 450,00.");
            return;
        }
        if (value == null) { fAmount.error("Укажите сумму платежа."); return; }
        if (date.getValue() == null) { fDate.error("Укажите дату платежа."); return; }
        if (bankOp.getText().isBlank()) { fBankOp.error("Укажите номер операции из выписки банка."); return; }
        Ref result = bankResult.getValue();
        if (result == null) { fResult.error("Выберите результат платежа по выписке банка."); return; }

        submit.setDisable(true);
        ClientDto c = client.getValue();
        LocalDate d = date.getValue();
        Async.run(() -> Api.registerPayment(c == null ? null : c.id(), inv.id(), bankOp.getText().trim(), value, d,
                result.code()), r -> {
            submit.setDisable(false);
            if (r.accepted()) {
                App.shell().navigate(new PaymentResultView(r, inv, value, d));
            } else {
                showRejection(r);
            }
        }, t -> {
            submit.setDisable(false);
            form.apply(t);
        });
    }

    private void showRejection(PaymentResultDto r) {
        int failed = failedCheck(r);
        setChecks(failed);
        if (failed == 3) fAmount.error(r.message());
        if (failed == 4) fDate.error(r.message());
        rejectBox.getChildren().setAll(Ui.label("Платёж не сохранён", "card-title", "text-red"),
                wrap("Причина: " + r.message()), Ui.muted("Ошибка записана в журнал ошибок."));
        rejectBox.setVisible(true);
        rejectBox.setManaged(true);
    }

    private static Label wrap(String s) {
        Label l = new Label(s);
        l.setWrapText(true);
        return l;
    }

    /** Определяет по ответу сервера, какое звено цепочки проверок остановило платёж; -2 – определить не удалось. */
    private static int failedCheck(PaymentResultDto r) {
        String reason = r.rejectionReason() == null ? "" : r.rejectionReason();
        String m = r.message() == null ? "" : r.message();
        if (reason.equals("BANK_REJECTED") || reason.equals("BANK_PENDING")) return 0;
        if (reason.equals("DUPLICATE")) return 5;
        if (m.startsWith("Счёт не найден") || m.startsWith("Клиент счёта")) return 1;
        if (m.contains("не принадлежит")) return 2;
        if (m.startsWith("Сумма")) return 3;
        if (m.startsWith("Дата")) return 4;
        return -2;
    }

    /** failed: -1 – проверка не выполнялась; иначе звенья до failed пройдены, failed – нарушено, остальные не проверялись. */
    private void setChecks(int failed) {
        for (int i = 0; i < CHECKS.length; i++) {
            Label icon = checkIcons[i];
            icon.getStyleClass().removeAll("check-ok", "check-fail", "check-idle");
            checkTexts[i].getStyleClass().remove("check-text-fail");
            if (failed >= 0 && i < failed) {
                icon.setText("✓");
                icon.getStyleClass().add("check-ok");
            } else if (failed >= 0 && i == failed) {
                icon.setText("!");
                icon.getStyleClass().add("check-fail");
                checkTexts[i].getStyleClass().add("check-text-fail");
            } else {
                icon.setText("•");
                icon.getStyleClass().add("check-idle");
            }
        }
    }

}
