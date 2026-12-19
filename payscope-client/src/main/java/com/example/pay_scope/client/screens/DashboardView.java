package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Экран «Дашборд»: показатели, распределение клиентов по способам оплаты, топ-5 по задержке, просроченные счета (UC-12, UC-14). */
public final class DashboardView extends View {

    private record Data(DashboardDto dash, DebtReportDto report) {}

    @Override public String title() { return "Дашборд: способы оплаты и платёжная дисциплина"; }
    @Override public String navKey() { return "dashboard"; }

    @Override
    public Node build() {
        VBox root = new VBox(16);
        load(root, () -> new Data(Api.dashboard(), Api.debtReport()), this::render);
        return root;
    }

    private Node render(Data data) {
        DashboardDto d = data.dash();
        DebtReportDto r = data.report();
        long unpaid = r.count("UNPAID") + r.count("PARTIALLY_PAID") + r.count("OVERDUE");
        long issued = unpaid + r.count("PAID");
        Double avg = d.averageRating();
        String avgStyle = avg == null ? null : avg >= 80 ? "text-green" : avg >= 50 ? "text-amber" : "text-red";

        HBox kpis = Ui.equalRow(14,
                Ui.kpi("Общая задолженность", Fmt.byn(d.totalDebt()), "по " + unpaid + " неоплаченным счетам", null),
                Ui.kpi("Просроченные счета", String.valueOf(d.overdueInvoices()), "из " + issued + " выставленных", "text-red"),
                Ui.kpi("Клиентов в базе", String.valueOf(d.clientsCount()), "зарегистрировано в системе", null),
                Ui.kpi("Средний рейтинг", avg == null ? "—" : Fmt.num1(avg),
                        avg == null ? "рейтинги ещё не рассчитаны" : "по текущим значениям", avgStyle));

        String[] selected = new String[1];
        VBox distribution = Ui.card(Ui.cardTitle("Распределение клиентов по способам оплаты"));
        if (d.paymentMethods().stream().mapToLong(MethodShare::clients).sum() == 0) {
            distribution.getChildren().add(Ui.empty("Нет договоров для отображения"));
        } else {
            Node donut = Charts.donut(d.paymentMethods(), key -> selected[0] = key);
            HBox prompt = Ui.row(10, Ui.muted("Выберите сегмент диаграммы или нажмите:"),
                    Ui.secondary("Список клиентов категории", () -> openCategory(selected[0], d.paymentMethods())));
            prompt.setAlignment(Pos.CENTER_RIGHT);
            distribution.getChildren().addAll(donut, prompt);
        }

        VBox top = Ui.card(Ui.cardTitle("Топ-5 клиентов по средней задержке оплаты, дн."));
        top.getChildren().add(d.topDelays().isEmpty() ? Ui.empty("Нет оплаченных счетов для расчёта")
                : Charts.delayBars(d.topDelays()));
        HBox mid = new HBox(14, distribution, top);
        HBox.setHgrow(distribution, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(top, javafx.scene.layout.Priority.ALWAYS);
        distribution.setPrefWidth(10);
        top.setPrefWidth(10);

        DataTable t = new DataTable(Col.left("Счёт", 1), Col.left("Клиент", 2.4), Col.left("Срок оплаты", 1.3),
                Col.right("Остаток, BYN", 1.3), Col.right("Задержка, дн.", 1.2), Col.left("Статус", 1.3));
        for (InvoiceDto i : d.recentOverdue()) {
            t.addRow(new Object[]{DataTable.bold(Fmt.invoiceNo(i.id())), i.clientName(), Fmt.date(i.dueDate()),
                            Fmt.money(i.balance()), Fmt.days(i.delayDays()), Ui.statusBadge(i.status(), i.statusName())},
                    () -> App.shell().navigate(new InvoiceCardView(i.id())));
        }
        if (d.recentOverdue().isEmpty()) t.showEmpty("Просроченных счетов нет");
        VBox tableCard = new VBox(Ui.cardHeader("Просроченные счета (последние)",
                Ui.secondary("Все счета →", () -> App.shell().navigate(new DebtView("OVERDUE")))), t);
        tableCard.getStyleClass().add("table-card");
        tableCard.getChildren().get(0).setStyle("-fx-padding: 12 16;");

        return new VBox(16, kpis, mid, tableCard);
    }

    private void openCategory(String method, List<MethodShare> shares) {
        if (method == null) {
            Toast.info("Выберите категорию на диаграмме.");
            return;
        }
        String name = shares.stream().filter(s -> s.method().equals(method)).map(MethodShare::name).findFirst().orElse(method);
        VBox host = new VBox();
        host.setMinHeight(120);
        Modal[] h = new Modal[1];
        h[0] = Modal.open("Клиенты категории «" + name + "»", 760, host,
                Ui.secondary("Закрыть", () -> h[0].close()));
        host.getChildren().setAll(Ui.spinner());
        Async.run(() -> Api.clientsByMethod(method), list -> {
            if (list.isEmpty()) { host.getChildren().setAll(Ui.empty("Клиентов нет")); return; }
            DataTable t = new DataTable(Col.left("Клиент", 2.4), Col.left("УНП", 1.2),
                    Col.left("Контактное лицо", 1.6), Col.left("Телефон", 1.6));
            for (ClientDto c : list) {
                t.addRow(new Object[]{DataTable.bold(c.name()), c.unp(), c.contactPerson(), c.phone()}, () -> {
                    h[0].close();
                    App.shell().navigate(new ClientCardView(c.id()));
                });
            }
            host.getChildren().setAll(t);
        }, t -> host.getChildren().setAll(Ui.errorPanel(t, () -> openCategoryReload(h[0], method, shares))));
    }

    private void openCategoryReload(Modal m, String method, List<MethodShare> shares) {
        m.close();
        openCategory(method, shares);
    }
}
