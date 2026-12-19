package com.example.pay_scope.client.ui;

import com.example.pay_scope.client.App;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Модальное окно поверх родительского экрана с затемнением фона. */
public final class Modal {
    private final StackPane dim = new StackPane();
    private final Shell shell;

    private Modal(Shell shell) { this.shell = shell; }

    public static Modal open(String title, double width, Node body, Node... footer) {
        Shell shell = App.shell();
        Modal m = new Modal(shell);

        Label x = Ui.label("✕", "modal-close");
        x.setOnMouseClicked(e -> m.close());
        HBox head = new HBox(Ui.label(title, "modal-title"), Ui.spacer(), x);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("modal-head");

        VBox bodyBox = new VBox(body);
        bodyBox.setPadding(new Insets(18, 22, 18, 22));

        VBox card = new VBox(head, bodyBox);
        if (footer.length > 0) {
            HBox foot = new HBox(10, footer);
            foot.setAlignment(Pos.CENTER_RIGHT);
            foot.getStyleClass().add("modal-foot");
            card.getChildren().add(foot);
        }
        card.getStyleClass().add("modal");
        card.setPrefWidth(width);
        card.setMaxWidth(width);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        m.dim.getStyleClass().add("modal-dim");
        m.dim.getChildren().add(card);
        m.dim.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) m.close();
        });
        shell.showModal(m.dim);
        Node first = body.lookup(".text-field");
        if (first instanceof TextInputControl t && !t.isDisabled()) t.requestFocus();
        return m;
    }

    public void close() { shell.hideModal(dim); }

    public static Button cancelButton(Modal[] holder) {
        return Ui.secondary("Отмена", () -> holder[0].close());
    }

    /** Подтверждение опасного действия. */
    public static void confirm(String title, String message, String okText, boolean danger, Runnable onOk) {
        Label text = new Label(message);
        text.setWrapText(true);
        text.getStyleClass().add("modal-text");
        Modal[] h = new Modal[1];
        Button ok = danger ? Ui.danger(okText, () -> { h[0].close(); onOk.run(); })
                : Ui.primary(okText, () -> { h[0].close(); onOk.run(); });
        h[0] = open(title, 440, text, cancelButton(h), ok);
    }
}
