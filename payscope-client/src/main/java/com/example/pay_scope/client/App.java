package com.example.pay_scope.client;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.api.Session;
import com.example.pay_scope.client.screens.LoginScreen;
import com.example.pay_scope.client.ui.Shell;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.Objects;

/** Клиентское приложение «Учёт расчётов с клиентами» (JavaFX). Бизнес-логика находится на сервере. */
public final class App extends Application {
    private static Scene scene;
    private static Shell shell;

    @Override
    public void start(Stage stage) {
        scene = new Scene(new StackPane(), 1366, 768);
        scene.getStylesheets().add(Objects.requireNonNull(App.class.getResource("/css/app.css")).toExternalForm());
        stage.setTitle("PayScope");
        stage.setMinWidth(1100);
        stage.setMinHeight(680);
        stage.setScene(scene);
        Api.C.setOnUnauthorized(() -> Platform.runLater(() -> {
            if (Session.active()) showLogin("Сеанс завершён: войдите заново (токен истёк или недействителен).");
        }));
        showLogin(null);
        stage.show();
    }

    public static void showLogin(String notice) {
        Session.clear();
        shell = null;
        scene.setRoot(new LoginScreen(notice));
    }

    public static void showShell() {
        shell = new Shell();
        scene.setRoot(shell);
    }

    /** Текущее главное окно; null, пока показан экран входа. */
    public static Shell shell() { return shell; }

    public static Scene scene() { return scene; }
}
