package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.ContractDto;
import com.example.pay_scope.client.model.Models.DealDto;
import com.example.pay_scope.client.ui.*;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.function.Consumer;

/** Форма «Новая сделка» / «Изменить сделку» (UC-05). */
public final class DealFormDialog {
    private DealFormDialog() {}

    public static void open(ContractDto contract, String clientName, DealDto existing, Consumer<DealDto> onSaved) {
        TextField contractField = new TextField(contract.number() + " · " + clientName);
        contractField.setDisable(true);
        DatePicker date = Ui.datePicker("дд.мм.гггг", existing == null ? LocalDate.now(Fmt.ZONE) : existing.date());
        TextArea desc = new TextArea(existing == null ? "" : existing.description());
        desc.setPromptText("Опишите товар, работу или услугу");
        desc.setPrefRowCount(3);
        desc.setWrapText(true);

        Form form = new Form();
        Field fDate = form.add("date", new Field("Дата сделки *", date));
        Field fDesc = form.add("description", new Field("Описание сделки *", desc));
        VBox body = new VBox(14, new Field("Договор", contractField).box, fDate.box, fDesc.box, form.general());
        date.setMaxWidth(200);

        Modal[] h = new Modal[1];
        Button save = Ui.primary("Сохранить", () -> { });
        save.setOnAction(e -> {
            form.clearErrors();
            if (date.getValue() == null) { fDate.error("Укажите дату сделки."); return; }
            if (desc.getText().isBlank()) { fDesc.error("Поле «Описание» обязательно для заполнения."); return; }
            save.setDisable(true);
            String id = existing == null ? null : existing.id();
            Async.run(() -> Api.saveDeal(id, contract.id(), date.getValue(), desc.getText().trim()), d -> {
                h[0].close();
                Toast.info(existing == null ? "Сделка зарегистрирована." : "Сделка сохранена.");
                onSaved.accept(d);
            }, t -> {
                save.setDisable(false);
                form.apply(t);
            });
        });
        h[0] = Modal.open(existing == null ? "Новая сделка" : "Изменить сделку", 520, body, Modal.cancelButton(h), save);
    }
}
