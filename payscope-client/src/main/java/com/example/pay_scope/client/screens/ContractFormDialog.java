package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.ClientDto;
import com.example.pay_scope.client.model.Models.ContractDto;
import com.example.pay_scope.client.model.Models.Ref;
import com.example.pay_scope.client.ui.*;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/** Форма «Новый договор» / «Изменить договор» (UC-04). Способ оплаты выбирается из справочника. */
public final class ContractFormDialog {
    private ContractFormDialog() {}

    public static void open(ClientDto client, ContractDto existing, Runnable onSaved) {
        TextField clientName = new TextField(client.name());
        clientName.setDisable(true);
        TextField number = new TextField(existing == null ? "" : existing.number());
        number.setPromptText("Д-2026/001");
        DatePicker date = Ui.datePicker("дд.мм.гггг", existing == null ? LocalDate.now(Fmt.ZONE) : existing.date());
        ComboBox<Ref> method = new ComboBox<>();
        method.getItems().addAll(Refs.methods());
        if (existing != null) {
            Refs.methods().stream().filter(r -> r.code().equals(existing.paymentMethod())).findFirst()
                    .ifPresent(method.getSelectionModel()::select);
        }
        method.setPromptText("Выберите способ оплаты");

        Form form = new Form();
        Field fClient = new Field("Клиент", clientName);
        Field fNumber = form.add("number", new Field("Номер договора *", number));
        Field fDate = form.add("date", new Field("Дата договора *", date));
        Field fMethod = form.add("paymentMethod", new Field("Способ оплаты *", method));
        VBox body = new VBox(14, Ui.equalRow(14, fClient.box, fNumber.box), Ui.equalRow(14, fDate.box, fMethod.box),
                form.general());

        Modal[] h = new Modal[1];
        Button save = Ui.primary("Сохранить", () -> { });
        save.setOnAction(e -> {
            form.clearErrors();
            if (number.getText().isBlank()) { fNumber.error("Поле «Номер договора» обязательно для заполнения."); return; }
            if (date.getValue() == null) { fDate.error("Укажите дату договора."); return; }
            if (method.getValue() == null) { fMethod.error("Выберите способ оплаты."); return; }
            save.setDisable(true);
            String id = existing == null ? null : existing.id();
            Async.run(() -> Api.saveContract(id, client.id(), number.getText().trim(), date.getValue(),
                    method.getValue().code()), c -> {
                h[0].close();
                Toast.info(existing == null ? "Договор добавлен." : "Договор сохранён.");
                onSaved.run();
            }, t -> {
                save.setDisable(false);
                form.apply(t);
            });
        });
        h[0] = Modal.open(existing == null ? "Новый договор" : "Изменить договор", 560, body, Modal.cancelButton(h), save);
    }
}
