package com.example.pay_scope.client.ui;

import javafx.concurrent.Task;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Выполнение запросов к серверу в фоновом потоке; результат и ошибка возвращаются в поток JavaFX. */
public final class Async {
    private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "payscope-io");
        t.setDaemon(true);
        return t;
    });

    private Async() {}

    public static <T> void run(Supplier<T> job, Consumer<T> ok, Consumer<Throwable> fail) {
        Task<T> task = new Task<>() {
            @Override protected T call() { return job.get(); }
        };
        task.setOnSucceeded(e -> ok.accept(task.getValue()));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            if (fail != null) fail.accept(ex); else Toast.error(ex);
        });
        POOL.execute(task);
    }

    public static <T> void run(Supplier<T> job, Consumer<T> ok) { run(job, ok, null); }

    public static void act(Runnable job, Runnable ok, Consumer<Throwable> fail) {
        run(() -> { job.run(); return Boolean.TRUE; }, v -> ok.run(), fail);
    }
}
