package com.example.pay_scope.client.ui;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Поле формы: подпись, элемент ввода и место для сообщения об ошибке под ним. */
public final class Field {
    public final VBox box = new VBox(4);
    private final Label error = new Label();
    private final Node control;

    public Field(String label, Node control) {
        this.control = control;
        error.getStyleClass().add("field-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        if (control instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
        box.getChildren().addAll(Ui.label(label, "field-label"), control, error);
    }

    public Node control() { return control; }

    public void error(String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
        if (!control.getStyleClass().contains("invalid")) control.getStyleClass().add("invalid");
    }

    public void clear() {
        error.setVisible(false);
        error.setManaged(false);
        control.getStyleClass().remove("invalid");
    }
}
