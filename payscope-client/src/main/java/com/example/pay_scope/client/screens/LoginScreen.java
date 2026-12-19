package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.api.Config;
import com.example.pay_scope.client.api.Session;
import com.example.pay_scope.client.ui.Async;
import com.example.pay_scope.client.ui.Field;
import com.example.pay_scope.client.ui.Refs;
import com.example.pay_scope.client.ui.Toast;
import com.example.pay_scope.client.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Экран «Вход» (UC-01). */
public final class LoginScreen extends HBox {
    private final TextField login = new TextField();
    private final PasswordField password = new PasswordField();
    private final TextField passwordShown = new TextField();
    private final Label error = Ui.label("", "field-error");
    private final Button submit;

    public LoginScreen(String notice) {
        VBox left = new VBox(16);
        left.getStyleClass().add("login-left");
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPadding(new Insets(0, 60, 0, 60));
        Label logo = Ui.label("P", "login-logo");
        logo.setAlignment(Pos.CENTER);
        Label sub = Ui.label("Аналитическое приложение для контроля взаиморасчётов и платёжной дисциплины", "login-sub");
        sub.setWrapText(true);
        sub.setMaxWidth(320);
        left.getChildren().addAll(logo, Ui.label("PayScope", "login-big"), sub);
        left.prefWidthProperty().bind(widthProperty().multiply(0.41));
        left.setMinWidth(380);

        passwordShown.managedProperty().bind(passwordShown.visibleProperty());
        passwordShown.setVisible(false);
        passwordShown.textProperty().bindBidirectional(password.textProperty());
        password.managedProperty().bind(password.visibleProperty());
        CheckBox show = new CheckBox("Показать пароль");
        show.selectedProperty().addListener((o, a, on) -> {
            passwordShown.setVisible(on);
            password.setVisible(!on);
        });
        StackPane pwdBox = new StackPane(password, passwordShown);

        error.setWrapText(true);
        error.setVisible(notice != null);
        error.setManaged(notice != null);
        if (notice != null) error.setText(notice);

        submit = Ui.primary("Войти", this::submit);
        submit.getStyleClass().add("login-btn");
        submit.setMaxWidth(Double.MAX_VALUE);
        login.setOnAction(e -> password.requestFocus());
        password.setOnAction(e -> submit());
        passwordShown.setOnAction(e -> submit());

        Label hint = Ui.muted("После 5 неудачных попыток вход блокируется на 15 минут");
        VBox form = new VBox(14,
                Ui.label("Вход в систему", "login-title"),
                Ui.muted("Введите логин и пароль"),
                new Field("Логин *", login).box,
                new Field("Пароль *", pwdBox).box,
                show, submit, error, hint);
        form.setMaxWidth(360);
        form.setPrefWidth(360);
        form.setAlignment(Pos.CENTER_LEFT);
        StackPane right = new StackPane(form);
        right.setStyle("-fx-background-color:#F4F6FA;");
        HBox.setHgrow(right, Priority.ALWAYS);
        getChildren().addAll(left, right);
    }

    private void submit() {
        String l = login.getText() == null ? "" : login.getText().trim();
        String p = password.getText() == null ? "" : password.getText();
        if (l.isEmpty() || p.isEmpty()) {
            showError("Введите логин и пароль.");
            return;
        }
        submit.setDisable(true);
        error.setVisible(false);
        error.setManaged(false);
        Async.run(() -> {
            var user = Api.login(l, p);
            Session.start(user);
            Refs.load();
            return user;
        }, u -> App.showShell(), t -> {
            Session.clear();
            submit.setDisable(false);
            showError(Toast.message(t));
        });
    }

    private void showError(String m) {
        error.setText(m);
        error.setVisible(true);
        error.setManaged(true);
    }
}
