package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.ui.*;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;

/** Диалог «Смена пароля» (доступен обеим ролям). */
public final class ChangePasswordDialog {
    private ChangePasswordDialog() {}

    public static void open() {
        PasswordField oldP = new PasswordField();
        PasswordField newP = new PasswordField();
        PasswordField repP = new PasswordField();
        Form form = new Form();
        Field f1 = form.add("oldPassword", new Field("Текущий пароль *", oldP));
        Field f2 = form.add("newPassword", new Field("Новый пароль (не менее 8 символов) *", newP));
        Field f3 = form.add("repeat", new Field("Повторите новый пароль *", repP));
        VBox body = new VBox(14, f1.box, f2.box, f3.box, form.general());

        Modal[] h = new Modal[1];
        Button save = Ui.primary("Сохранить", () -> { });
        save.setOnAction(e -> {
            form.clearErrors();
            if (oldP.getText().isEmpty()) { f1.error("Введите текущий пароль."); return; }
            if (!newP.getText().equals(repP.getText())) { f3.error("Пароли не совпадают"); return; }
            save.setDisable(true);
            Async.act(() -> Api.changePassword(oldP.getText(), newP.getText()), () -> {
                h[0].close();
                Toast.info("Пароль изменён.");
            }, t -> {
                save.setDisable(false);
                form.apply(t);
            });
        });
        h[0] = Modal.open("Смена пароля", 460, body, Modal.cancelButton(h), save);
    }
}
