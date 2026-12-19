package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Crumb;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.Map;

/** Экран «Рейтинг клиента: динамика и задержки» (UC-13, FR-32). */
public final class RatingDetailsView extends View {

    private record Data(RatingDetails details, Map<String, String> contractByInvoice) {}

    private final String clientId;
    private final String clientName;

    public RatingDetailsView(String clientId, String clientName) {
        this.clientId = clientId;
        this.clientName = clientName;
    }

    @Override public String title() { return "Рейтинг клиента: динамика и задержки"; }
    @Override public String navKey() { return "ratings"; }

    @Override
    public Node build() {
        VBox root = new VBox(14);
        load(root, () -> {
            RatingDetails d = Api.ratingDetails(clientId);
            Map<String, String> map = new HashMap<>();
            try {
                for (ContractDto c : Api.contracts(clientId)) {
                    for (DealWithInvoices dw : Api.dealsWithInvoices(c.id())) {
                        for (InvoiceDto i : dw.invoices()) map.put(i.id(), c.number());
                    }
                }
            } catch (RuntimeException ignored) { }
            return new Data(d, map);
        }, this::render);
        return root;
    }

    private Node render(Data data) {
        RatingDetails d = data.details();
        HBox crumbs = Ui.breadcrumb(new Crumb("Рейтинг клиентов", () -> App.shell().navigate(new RatingsView())),
                new Crumb(clientName, () -> App.shell().navigate(new ClientCardView(clientId))));
        RatingDto cur = d.current();

        VBox chartCard = Ui.card(Ui.cardTitle("Динамика рейтинга по датам расчёта"));
        if (d.dynamics().isEmpty()) chartCard.getChildren().add(Ui.empty("Рейтинг не рассчитан"));
        else chartCard.getChildren().add(Charts.ratingLine(d.dynamics(), cur != null && "LOW".equals(cur.category())));

        VBox curCard = Ui.card(Ui.cardTitle("Текущий рейтинг"));
        curCard.setAlignment(Pos.TOP_CENTER);
        if (cur == null) {
            curCard.getChildren().add(Ui.muted("Рейтинг не рассчитан"));
        } else {
            Label score = Ui.label(String.valueOf(cur.score()), "big-score");
            score.setStyle("-fx-font-size:64px; -fx-text-fill:" + Labels.categoryColor(cur.category()) + ";");
            long closed = d.delays().stream().filter(x -> "PAID".equals(x.status())).count();
            curCard.getChildren().addAll(score, Ui.muted("из 100"), Ui.categoryBadge(cur.category(), cur.categoryName()),
                    Ui.muted("Дата расчёта: " + Fmt.dateOf(cur.calculatedAt())),
                    Ui.muted("Просрочек: " + (cur.delayedInvoicesCount() == null ? "—" : cur.delayedInvoicesCount())
                            + " из " + closed + " закрытых счетов"),
                    Ui.muted("Средняя задержка: " + Fmt.num1(cur.avgDelayDays()) + " дн."));
        }
        curCard.setPrefWidth(280);
        curCard.setMinWidth(260);
        curCard.setMaxWidth(300);
        HBox.setHgrow(chartCard, Priority.ALWAYS);
        HBox top = new HBox(14, chartCard, curCard);

        DataTable t = new DataTable(Col.left("Счёт", 1), Col.left("Договор", 1.2), Col.left("Срок оплаты", 1.2),
                Col.left("Дата погашения", 1.2), Col.right("Задержка, дн.", 1), Col.left("Результат", 1.3));
        for (DelayRecord r : d.delays()) {
            t.addRow(new Object[]{DataTable.bold(Fmt.invoiceNo(r.invoiceId())),
                            data.contractByInvoice().getOrDefault(r.invoiceId(), "—"), Fmt.date(r.dueDate()),
                            Fmt.date(r.paidDate()), Fmt.days(r.delayDays()), Ui.statusBadge(r.status(), r.statusName())},
                    () -> App.shell().navigate(new InvoiceCardView(r.invoiceId())));
        }
        if (d.delays().isEmpty()) t.showEmpty("Задержек по счетам нет");
        Label head = Ui.cardTitle("История задержек по счетам");
        head.setStyle("-fx-padding: 12 16;");
        VBox history = new VBox(head, t);
        history.getStyleClass().add("table-card");
        return new VBox(12, crumbs, top, history);
    }
}
