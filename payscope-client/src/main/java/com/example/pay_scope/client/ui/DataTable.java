package com.example.pay_scope.client.ui;

import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

/** Таблица в стиле макетов: строка заголовка и строки данных, в ячейках – текст или произвольные элементы. */
public final class DataTable extends VBox {

    public record Col(String title, double weight, Pos align) {
        public static Col left(String t, double w) { return new Col(t, w, Pos.CENTER_LEFT); }
        public static Col right(String t, double w) { return new Col(t, w, Pos.CENTER_RIGHT); }
        public static Col center(String t, double w) { return new Col(t, w, Pos.CENTER); }
    }

    private final Col[] cols;
    private final List<Region> rows = new ArrayList<>();

    public DataTable(Col... cols) {
        this.cols = cols;
        getStyleClass().add("table");
        Object[] titles = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) titles[i] = cols[i].title();
        GridPane head = grid(titles, true);
        head.getStyleClass().add("table-header");
        getChildren().add(head);
    }

    public Region addRow(Object[] cells, Runnable onClick) {
        GridPane row = grid(cells, false);
        row.getStyleClass().add("table-row");
        if (onClick != null) {
            row.getStyleClass().add("clickable");
            row.setOnMouseClicked(e -> onClick.run());
        }
        rows.add(row);
        getChildren().add(row);
        return row;
    }

    public void clear() {
        getChildren().remove(1, getChildren().size());
        rows.clear();
    }

    public void select(Region row) {
        for (Region r : rows) r.getStyleClass().remove("selected");
        if (row != null && !row.getStyleClass().contains("selected")) row.getStyleClass().add("selected");
    }

    public void showEmpty(String text) {
        clear();
        getChildren().add(Ui.empty(text));
    }

    public int rowCount() { return rows.size(); }

    private GridPane grid(Object[] cells, boolean header) {
        GridPane gp = new GridPane();
        double sum = 0;
        for (Col c : cols) sum += c.weight();
        for (Col c : cols) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(c.weight() / sum * 100);
            cc.setMinWidth(30);
            gp.getColumnConstraints().add(cc);
        }
        for (int i = 0; i < cols.length; i++) {
            Object o = i < cells.length ? cells[i] : "";
            Node n;
            if (o instanceof Node node) {
                n = node;
                if (node instanceof Label ln && ln.getStyleClass().contains("td")) {
                    ln.setMaxWidth(Double.MAX_VALUE);
                    ln.setAlignment(cols[i].align());
                    if (cols[i].align() == Pos.CENTER_RIGHT) ln.setStyle("-fx-padding: 0 14 0 0;");
                }
            } else {
                Label l = new Label(o == null ? "" : o.toString());
                l.setMaxWidth(Double.MAX_VALUE);
                l.setAlignment(cols[i].align());
                l.getStyleClass().add(header ? "th" : "td");
                if (cols[i].align() == Pos.CENTER_RIGHT) l.setStyle("-fx-padding: 0 14 0 0;");
                n = l;
            }
            GridPane.setHalignment(n, switch (cols[i].align()) {
                case CENTER_RIGHT -> HPos.RIGHT;
                case CENTER -> HPos.CENTER;
                default -> HPos.LEFT;
            });
            GridPane.setHgrow(n, Priority.NEVER);
            gp.add(n, i, 0);
        }
        return gp;
    }

    /** Ячейка с жирным текстом. */
    public static Label bold(String text) {
        Label l = new Label(text);
        l.getStyleClass().addAll("td", "td-bold");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    /** Ячейка с цветным текстом (css-класс text-red, text-green и т. п.). */
    public static Label colored(String text, String style) {
        Label l = new Label(text);
        l.getStyleClass().addAll("td", style);
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }
}
