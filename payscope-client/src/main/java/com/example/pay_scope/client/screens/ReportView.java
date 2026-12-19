package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Экран «Отчёт по расчётам с клиентами»: задолженность по клиентам и счета по статусам, экспорт в PDF (FR-29). */
public final class ReportView extends View {
    private final ComboBox<Choice<DebtRow>> client = Ui.choices("Клиент: все", List.of(), r -> r.clientName());
    private final VBox host = new VBox();
    private DebtReportDto current;
    private List<DebtRow> shown = List.of();

    @Override public String title() { return "Отчёт по расчётам с клиентами"; }
    @Override public String navKey() { return "report"; }

    @Override
    public Node build() {
        client.valueProperty().addListener((o, a, b) -> { if (current != null) host.getChildren().setAll(render(current)); });
        HBox bar = Ui.filterBar(client, Ui.spacer(), Ui.primary("Сформировать", this::generate),
                Ui.secondary("Экспорт PDF", this::export));
        generate();
        return new VBox(14, bar, host);
    }

    private void generate() {
        load(host, Api::debtReport, r -> {
            current = r;
            DebtRow selected = Ui.value(client);
            client.getItems().remove(1, client.getItems().size());
            Ui.addChoices(client, r.rows(), DebtRow::clientName);
            if (selected != null) {
                for (Choice<DebtRow> c : client.getItems()) {
                    if (c.value() != null && c.value().clientId().equals(selected.clientId())) client.getSelectionModel().select(c);
                }
            }
            return render(r);
        });
    }

    private Node render(DebtReportDto r) {
        DebtRow only = Ui.value(client);
        shown = only == null ? r.rows() : r.rows().stream().filter(x -> x.clientId().equals(only.clientId())).toList();

        HBox kpis = new HBox(40);
        kpis.getChildren().add(kpi("Общая задолженность, BYN", Fmt.money(r.totalDebt()), "text-red"));
        for (Ref s : Refs.statuses()) kpis.getChildren().add(kpi("Счетов «" + s.name() + "»", String.valueOf(r.count(s.code())), null));

        DataTable t = new DataTable(Col.left("Клиент", 3), Col.right("Счетов с задолженностью", 1.6), Col.right("Задолженность, BYN", 1.6));
        BigDecimal sum = BigDecimal.ZERO;
        long count = 0;
        for (DebtRow row : shown) {
            sum = sum.add(row.totalDebt());
            count += row.unpaidInvoices();
            t.addRow(new Object[]{row.clientName(), String.valueOf(row.unpaidInvoices()), Fmt.money(row.totalDebt())},
                    () -> App.shell().navigate(new ClientCardView(row.clientId())));
        }
        if (shown.isEmpty()) t.showEmpty("Задолженности нет");
        else t.addRow(new Object[]{DataTable.bold("Итого"), DataTable.bold(String.valueOf(count)), DataTable.bold(Fmt.money(sum))}, null);

        Label title = Ui.label("Отчёт «Состояние расчётов с клиентами»", "card-title");
        title.setStyle("-fx-font-size:16px;");
        Label sub = Ui.muted("По состоянию на " + Fmt.date(r.asOf()) + " · сформирован "
                + Fmt.dateTime(java.time.Instant.now()));
        VBox head = new VBox(4, title, sub, kpis);
        head.setSpacing(10);
        head.setStyle("-fx-padding: 16;");
        VBox card = new VBox(head, t);
        card.getStyleClass().add("table-card");
        return card;
    }

    private static VBox kpi(String title, String value, String style) {
        Label v = Ui.label(value, "kpi-value");
        if (style != null) v.getStyleClass().add(style);
        return new VBox(2, Ui.label(title, "kpi-title"), v);
    }

    private void export() {
        if (current == null) {
            Toast.info("Сначала сформируйте отчёт.");
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Сохранить отчёт");
        fc.setInitialFileName("Отчёт_расчёты_" + LocalDate.now(Fmt.ZONE) + ".pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        File file = fc.showSaveDialog(App.scene().getWindow());
        if (file == null) return;
        List<List<String>> rows = new ArrayList<>();
        BigDecimal sum = BigDecimal.ZERO;
        long count = 0;
        for (DebtRow r : shown) {
            rows.add(List.of(r.clientName(), String.valueOf(r.unpaidInvoices()), Fmt.money(r.totalDebt())));
            sum = sum.add(r.totalDebt());
            count += r.unpaidInvoices();
        }
        rows.add(List.of("Итого", String.valueOf(count), Fmt.money(sum)));
        String sub = "По состоянию на " + Fmt.date(current.asOf()) + ". Сформирован " + Fmt.dateTime(java.time.Instant.now());
        Async.act(() -> {
            try {
                PdfExporter.export(file, "Отчёт «Состояние расчётов с клиентами»", sub,
                        List.of("Клиент", "Счетов с задолженностью", "Задолженность, BYN"), rows, new float[]{3f, 1.6f, 1.6f});
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
        }, () -> Toast.info("Отчёт сохранён: " + file.getName()), Toast::error);
    }
}
