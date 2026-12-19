package com.example.pay_scope.client.ui;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.ApiException;
import javafx.animation.PauseTransition;
import javafx.scene.control.Label;
import javafx.util.Duration;

/** Кратковременные сообщения в правом нижнем углу окна. */
public final class Toast {
    private Toast() {}

    public static String message(Throwable t) {
        if (t instanceof ApiException e) return e.getMessage();
        return "Непредвиденная ошибка" + (t == null || t.getMessage() == null ? "." : ": " + t.getMessage());
    }

    public static void info(String text) { show(text, false); }

    public static void error(Throwable t) { show(message(t), true); }

    public static void show(String text, boolean error) {
        Shell shell = App.shell();
        if (shell == null) return;
        Label l = new Label(text);
        l.setWrapText(true);
        l.setMaxWidth(420);
        l.getStyleClass().addAll("toast", error ? "toast-error" : "toast-ok");
        shell.toastLayer().getChildren().add(l);
        PauseTransition p = new PauseTransition(Duration.seconds(error ? 7 : 4));
        p.setOnFinished(e -> shell.toastLayer().getChildren().remove(l));
        l.setOnMouseClicked(e -> shell.toastLayer().getChildren().remove(l));
        p.play();
    }
}
