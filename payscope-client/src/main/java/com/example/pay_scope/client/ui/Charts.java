package com.example.pay_scope.client.ui;

import com.example.pay_scope.client.model.Models.DelayBar;
import com.example.pay_scope.client.model.Models.MethodShare;
import com.example.pay_scope.client.model.Models.RatingPoint;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;

import java.util.*;
import java.util.function.Consumer;

/** Диаграммы информационной панели и экранов рейтинга. */
public final class Charts {
    private static final String[] METHOD_COLORS = {"#2F6FED", "#7A4FD1", "#0E9FA8"};

    private Charts() {}

    /** Кольцевая диаграмма с легендой; выбор сегмента (щелчок по сегменту или строке легенды) передаётся в onSelect. */
    public static Node donut(List<MethodShare> data, Consumer<String> onSelect) {
        long total = data.stream().mapToLong(MethodShare::clients).sum();
        PieChart pie = new PieChart();
        pie.setLegendVisible(false);
        pie.setLabelsVisible(false);
        pie.setStartAngle(90);
        pie.setAnimated(false);
        pie.setPrefSize(250, 250);
        pie.setMinSize(250, 250);
        pie.setMaxSize(250, 250);
        pie.getStyleClass().add("donut");

        List<PieChart.Data> slices = new ArrayList<>();
        for (MethodShare m : data) slices.add(new PieChart.Data(m.name(), Math.max(0, m.clients())));
        if (total == 0) slices.forEach(s -> s.setPieValue(1));
        pie.setData(javafx.collections.FXCollections.observableArrayList(slices));

        Circle hole = new Circle(64, Color.WHITE);
        hole.setMouseTransparent(true);
        Label count = Ui.label(String.valueOf(total), "donut-total");
        VBox center = new VBox(0, count, Ui.muted("клиентов"));
        center.setAlignment(Pos.CENTER);
        center.setMouseTransparent(true);
        StackPane chart = new StackPane(pie, hole, center);

        VBox legend = new VBox(14);
        legend.setAlignment(Pos.CENTER_LEFT);
        List<HBox> legendRows = new ArrayList<>();
        Runnable[] selectors = new Runnable[data.size()];
        for (int i = 0; i < data.size(); i++) {
            MethodShare m = data.get(i);
            int idx = i;
            Region sq = new Region();
            sq.setMinSize(12, 12);
            sq.setMaxSize(12, 12);
            sq.setStyle("-fx-background-color:" + METHOD_COLORS[i % METHOD_COLORS.length] + "; -fx-background-radius:3;");
            VBox text = new VBox(1, Ui.label(m.name(), "legend-name"),
                    Ui.muted(m.clients() + " клиентов · " + Fmt.percent(m.sharePercent())));
            HBox row = new HBox(10, sq, text);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("legend-row");
            legendRows.add(row);
            Runnable select = () -> {
                for (int k = 0; k < legendRows.size(); k++) {
                    legendRows.get(k).getStyleClass().remove("legend-selected");
                    Node n = slices.get(k).getNode();
                    if (n != null) n.setStyle(k == idx ? "-fx-effect: dropshadow(gaussian, rgba(27,36,51,0.45), 12, 0.2, 0, 2);" : "");
                }
                row.getStyleClass().add("legend-selected");
                onSelect.accept(m.method());
            };
            selectors[i] = select;
            row.setOnMouseClicked(e -> select.run());
            PieChart.Data sl = slices.get(i);
            if (sl.getNode() != null) sl.getNode().setOnMouseClicked(e -> select.run());
            sl.nodeProperty().addListener((o, a, n) -> { if (n != null) n.setOnMouseClicked(e -> select.run()); });
            legend.getChildren().add(row);
        }
        if (selectors.length > 0) javafx.application.Platform.runLater(selectors[0]);
        HBox box = new HBox(28, chart, legend);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Горизонтальные столбцы задержки по клиентам; цвет задаёт сервер (GREEN, AMBER, RED). */
    public static Node delayBars(List<DelayBar> bars) {
        double max = bars.stream().mapToDouble(DelayBar::avgDelayDays).max().orElse(1);
        if (max <= 0) max = 1;
        VBox box = new VBox(16);
        for (DelayBar b : bars) {
            Label name = Ui.label(b.clientName(), "bar-name");
            name.setPrefWidth(190);
            name.setMinWidth(190);
            Region fill = new Region();
            fill.setPrefHeight(11);
            fill.setStyle("-fx-background-radius:6; -fx-background-color:" + switch (b.severity() == null ? "" : b.severity()) {
                case "GREEN" -> "#1E9E5A";
                case "AMBER" -> "#D98A00";
                default -> "#D64545";
            } + ";");
            StackPane track = new StackPane(fill);
            track.getStyleClass().add("bar-track");
            track.setAlignment(Pos.CENTER_LEFT);
            double ratio = Math.max(0.03, b.avgDelayDays() / max);
            fill.maxWidthProperty().bind(track.widthProperty().multiply(ratio));
            fill.prefWidthProperty().bind(track.widthProperty().multiply(ratio));
            HBox.setHgrow(track, Priority.ALWAYS);
            Label val = Ui.label(Fmt.num1(b.avgDelayDays()), "bar-value");
            val.setPrefWidth(46);
            val.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(12, name, track, val);
            row.setAlignment(Pos.CENTER_LEFT);
            box.getChildren().add(row);
        }
        return box;
    }

    /** Линейный график динамики рейтинга с подписями значений у точек. */
    public static LineChart<String, Number> ratingLine(List<RatingPoint> points, boolean red) {
        CategoryAxis x = new CategoryAxis();
        x.setAnimated(false);
        NumberAxis y = new NumberAxis();
        y.setAnimated(false);
        y.setAutoRanging(false);
        y.setMinorTickVisible(false);
        int min = points.stream().mapToInt(RatingPoint::score).min().orElse(0);
        int max = points.stream().mapToInt(RatingPoint::score).max().orElse(100);
        int lo = Math.max(0, (int) Math.floor((min - 5) / 5.0) * 5);
        int hi = Math.min(100, (int) Math.ceil((max + 5) / 5.0) * 5);
        if (hi - lo < 10) hi = Math.min(100, lo + 10);
        y.setLowerBound(lo);
        y.setUpperBound(hi);
        y.setTickUnit(hi - lo <= 30 ? 5 : 10);

        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setMinHeight(240);
        chart.setPrefHeight(250);
        chart.getStyleClass().add(red ? "line-red" : "line-blue");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        Set<String> used = new HashSet<>();
        for (RatingPoint p : points) {
            String label = Fmt.shortDate(p.calculatedAt());
            while (!used.add(label)) label += "\u200B";
            XYChart.Data<String, Number> d = new XYChart.Data<>(label, p.score());
            d.setNode(dot(p.score(), red));
            series.getData().add(d);
        }
        chart.getData().add(series);
        return chart;
    }

    private static Node dot(int score, boolean red) {
        StackPane dot = new StackPane();
        dot.setPrefSize(9, 9);
        dot.setMinSize(9, 9);
        dot.setMaxSize(9, 9);
        dot.setStyle("-fx-background-color:white; -fx-background-radius:5; -fx-border-radius:5; -fx-border-width:2; -fx-border-color:"
                + (red ? "#D64545" : "#2F6FED") + ";");
        Label l = new Label(String.valueOf(score));
        l.getStyleClass().add("chart-point-label");
        l.setManaged(false);
        l.layoutXProperty().bind(dot.widthProperty().subtract(l.widthProperty()).divide(2));
        l.setLayoutY(-20);
        l.setMouseTransparent(true);
        dot.getChildren().add(l);
        dot.sceneProperty().addListener((o, a, sc) -> {
            if (sc != null) {
                l.applyCss();
                l.autosize();
            }
        });
        return dot;
    }

    /** Миниатюрный график без осей для карточки клиента. */
    public static Node sparkline(List<RatingPoint> points) {
        Pane pane = new Pane();
        pane.setMinHeight(70);
        pane.setPrefHeight(70);
        Runnable draw = () -> {
            pane.getChildren().clear();
            if (points.isEmpty() || pane.getWidth() <= 0) return;
            double w = pane.getWidth() - 16;
            double h = pane.getHeight() - 16;
            int min = points.stream().mapToInt(RatingPoint::score).min().orElse(0);
            int max = points.stream().mapToInt(RatingPoint::score).max().orElse(1);
            double span = Math.max(1, max - min);
            Polyline line = new Polyline();
            line.setStroke(Color.web("#2F6FED"));
            line.setStrokeWidth(2);
            List<Circle> dots = new ArrayList<>();
            for (int i = 0; i < points.size(); i++) {
                double px = 8 + (points.size() == 1 ? w / 2 : w * i / (points.size() - 1));
                double py = 8 + h - h * (points.get(i).score() - min) / span;
                line.getPoints().addAll(px, py);
                Circle c = new Circle(px, py, 3.5, Color.WHITE);
                c.setStroke(Color.web("#2F6FED"));
                c.setStrokeWidth(2);
                dots.add(c);
            }
            pane.getChildren().add(line);
            pane.getChildren().addAll(dots);
        };
        pane.widthProperty().addListener((o, a, b) -> draw.run());
        pane.heightProperty().addListener((o, a, b) -> draw.run());
        pane.setPadding(new Insets(0));
        return pane;
    }
}
