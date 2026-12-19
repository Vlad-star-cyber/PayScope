package com.example.pay_scope.client.ui;

import com.example.pay_scope.client.api.ApiException;
import javafx.scene.control.Label;

import java.util.LinkedHashMap;
import java.util.Map;

/** Набор полей формы: сопоставляет ошибки сервера (fieldErrors) с полями по имени. */
public final class Form {
    private final Map<String, Field> fields = new LinkedHashMap<>();
    private final Label general = new Label();

    public Form() {
        general.getStyleClass().add("field-error");
        general.setWrapText(true);
        general.setVisible(false);
        general.setManaged(false);
    }

    public Field add(String key, Field f) {
        fields.put(key, f);
        return f;
    }

    public Label general() { return general; }

    public void clearErrors() {
        fields.values().forEach(Field::clear);
        general.setVisible(false);
        general.setManaged(false);
    }

    public void fieldError(String key, String message) {
        Field f = fields.get(key);
        if (f != null) f.error(message); else showGeneral(message);
    }

    /** Показывает ошибки сервера под полями; сообщение без привязки к полю – общим текстом. */
    public void apply(Throwable t) {
        clearErrors();
        if (t instanceof ApiException e && !e.fieldErrors().isEmpty()) {
            boolean any = false;
            for (var en : e.fieldErrors().entrySet()) {
                Field f = fields.get(en.getKey());
                if (f != null) { f.error(en.getValue()); any = true; }
            }
            if (any) return;
        }
        showGeneral(Toast.message(t));
    }

    private void showGeneral(String m) {
        general.setText(m);
        general.setVisible(true);
        general.setManaged(true);
    }
}
