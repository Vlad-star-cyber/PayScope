package com.example.pay_scope.client;

import javafx.application.Application;

/** Точка входа для запуска из jar: класс не наследует Application, поэтому JavaFX стартует и с classpath. */
public final class Launcher {
    private Launcher() {}

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
