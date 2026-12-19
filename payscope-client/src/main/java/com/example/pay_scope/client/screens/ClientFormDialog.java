package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.ClientDto;
import com.example.pay_scope.client.ui.*;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** Форма «Новый клиент» / «Изменить клиента» (UC-03). */
public final class ClientFormDialog {
    private ClientFormDialog() {}

    public static void open(ClientDto existing, Runnable onSaved) {
        TextField name = new TextField(existing == null ? "" : nz(existing.name()));
        TextField unp = new TextField(existing == null ? "" : nz(existing.unp()));
        TextField contact = new TextField(existing == null ? "" : nz(existing.contactPerson()));
        TextField phone = new TextField(existing == null ? "" : nz(existing.phone()));
        TextField email = new TextField(existing == null ? "" : nz(existing.email()));
        TextField address = new TextField(existing == null ? "" : nz(existing.address()));
        name.setPromptText("ООО «Новый клиент»");
        unp.setPromptText("9 цифр");
        contact.setPromptText("Фамилия И.О.");
        phone.setPromptText("+375 XX XXX-XX-XX");
        email.setPromptText("name@company.by");
        address.setPromptText("Введите адрес");

        Form form = new Form();
        Field fName = form.add("name", new Field("Наименование / ФИО *", name));
        Field fUnp = form.add("unp", new Field("УНП *", unp));
        Field fContact = form.add("contactPerson", new Field("Контактное лицо", contact));
        Field fPhone = form.add("phone", new Field("Телефон *", phone));
        Field fEmail = form.add("email", new Field("Email", email));
        Field fAddr = form.add("address", new Field("Адрес", address));
        VBox body = new VBox(14, fName.box, Ui.equalRow(14, fUnp.box, fContact.box),
                Ui.equalRow(14, fPhone.box, fEmail.box), fAddr.box, form.general());

        Modal[] h = new Modal[1];
        Button save = Ui.primary("Сохранить", () -> { });
        save.setOnAction(e -> {
            form.clearErrors();
            if (name.getText().isBlank()) { fName.error("Поле «Наименование» обязательно для заполнения."); return; }
            if (!unp.getText().trim().matches("[0-9]{9}")) { fUnp.error("УНП должен состоять ровно из 9 цифр."); return; }
            if (phone.getText().isBlank()) { fPhone.error("Укажите телефон в формате +375 XX XXX-XX-XX."); return; }
            save.setDisable(true);
            String id = existing == null ? null : existing.id();
            Async.run(() -> Api.saveClient(id, name.getText(), unp.getText(), contact.getText(), phone.getText(),
                    email.getText(), address.getText()), c -> {
                h[0].close();
                Toast.info(existing == null ? "Клиент добавлен." : "Карточка клиента сохранена.");
                onSaved.run();
            }, t -> {
                save.setDisable(false);
                form.apply(t);
            });
        });
        h[0] = Modal.open(existing == null ? "Новый клиент" : "Изменить клиента", 560, body, Modal.cancelButton(h), save);
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
