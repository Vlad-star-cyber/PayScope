package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.ClientDto;
import com.example.pay_scope.client.model.Models.Ref;
import com.example.pay_scope.client.ui.*;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;

/** Форма «Новая учётная запись» (UC-02, FR-05): для роли «Клиент» обязателен выбор клиента из справочника. */
public final class UserFormDialog {
    private UserFormDialog() {}

    public static void open(List<ClientDto> clients, Runnable onSaved) {
        TextField login = new TextField();
        login.setPromptText("Не менее 3 символов");
        PasswordField password = new PasswordField();
        ComboBox<Ref> role = new ComboBox<>();
        role.getItems().addAll(Refs.roles());
        role.getSelectionModel().selectLast();
        ComboBox<ClientDto> client = new ComboBox<>();
        client.getItems().addAll(clients);
        client.setPromptText("Выберите из справочника");

        Form form = new Form();
        Field fLogin = form.add("login", new Field("Логин *", login));
        Field fPwd = form.add("password", new Field("Временный пароль *", password));
        Field fRole = form.add("role", new Field("Роль *", role));
        Field fClient = form.add("clientId", new Field("Клиент (для роли «Клиент») *", client));
        role.valueProperty().addListener((o, a, r) -> {
            boolean isClient = r != null && r.code().equals("CLIENT");
            client.setDisable(!isClient);
            if (!isClient) client.setValue(null);
        });
        client.setDisable(role.getValue() == null || !role.getValue().code().equals("CLIENT"));
        VBox body = new VBox(14, Ui.equalRow(14, fLogin.box, fPwd.box), Ui.equalRow(14, fRole.box, fClient.box),
                Ui.muted("Минимальная длина пароля — 8 символов"), form.general());

        Modal[] h = new Modal[1];
        Button save = Ui.primary("Сохранить", () -> { });
        save.setOnAction(e -> {
            form.clearErrors();
            if (login.getText().isBlank()) { fLogin.error("Поле «Логин» обязательно для заполнения."); return; }
            if (password.getText().length() < 8) { fPwd.error("Пароль должен содержать не менее 8 символов."); return; }
            Ref r = role.getValue();
            if (r == null) { fRole.error("Выберите роль."); return; }
            if (r.code().equals("CLIENT") && client.getValue() == null) { fClient.error("Выберите клиента для роли «Клиент»."); return; }
            save.setDisable(true);
            String clientId = r.code().equals("CLIENT") ? client.getValue().id() : null;
            Async.run(() -> Api.createUser(login.getText().trim(), password.getText(), r.code(), clientId), u -> {
                h[0].close();
                Toast.info("Учётная запись создана.");
                onSaved.run();
            }, t -> {
                save.setDisable(false);
                form.apply(t);
            });
        });
        h[0] = Modal.open("Новая учётная запись", 600, body, Modal.cancelButton(h), save);
    }
}
