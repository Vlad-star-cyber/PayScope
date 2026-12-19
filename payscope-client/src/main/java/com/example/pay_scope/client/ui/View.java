package com.example.pay_scope.client.ui;

import javafx.scene.Node;
import javafx.scene.layout.Pane;

import java.util.function.Function;
import java.util.function.Supplier;

/** Экран приложения: заголовок, пункт бокового меню для подсветки и содержимое. */
public abstract class View {
    private boolean disposed;

    public abstract String title();

    /** Ключ пункта бокового меню, который подсвечивается на этом экране. */
    public abstract String navKey();

    public abstract Node build();

    public final void dispose() { disposed = true; }

    protected final boolean disposed() { return disposed; }

    /** Загружает данные в фоне и подставляет результат отрисовки в host; ошибка показывается с кнопкой «Повторить». */
    protected final <T> void load(Pane host, Supplier<T> job, Function<T, Node> render) {
        host.getChildren().setAll(Ui.spinner());
        Async.run(job, value -> {
            if (disposed) return;
            try {
                host.getChildren().setAll(render.apply(value));
            } catch (RuntimeException e) {
                host.getChildren().setAll(Ui.errorPanel(e, () -> load(host, job, render)));
            }
        }, t -> {
            if (disposed) return;
            host.getChildren().setAll(Ui.errorPanel(t, () -> load(host, job, render)));
        });
    }
}
