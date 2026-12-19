package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.NotificationDto;
import com.example.pay_scope.client.ui.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Экран «Уведомления о платежах» (UC-18): единственное изменяющее действие клиента – отметка прочитанным (FR-38). */
public final class NotificationsView extends View {
    private final List<NotificationDto> items = new ArrayList<>();
    private final VBox listBox = new VBox();
    private final VBox details = Ui.card(Ui.cardTitle("Уведомление о платеже"), Ui.muted("Выберите уведомление в списке"));
    private String selectedId;

    @Override public String title() { return "Уведомления о платежах"; }
    @Override public String navKey() { return "notifications"; }

    @Override
    public Node build() {
        VBox listCard = new VBox(listBox);
        listCard.getStyleClass().add("table-card");
        HBox.setHgrow(listCard, Priority.ALWAYS);
        details.setPrefWidth(380);
        details.setMinWidth(340);
        details.setMaxWidth(420);
        details.setPadding(new javafx.geometry.Insets(16));
        HBox split = new HBox(14, listCard, details);
        split.setAlignment(Pos.TOP_LEFT);
        VBox root = new VBox(split);
        load(listBox, () -> Api.notifications(0, 100).content(), list -> {
            items.clear();
            items.addAll(list);
            return renderList();
        });
        return root;
    }

    private Node renderList() {
        VBox box = new VBox();
        if (items.isEmpty()) return Ui.empty("Уведомлений нет");
        for (NotificationDto n : items) {
            Region dot = new Region();
            dot.getStyleClass().add("notif-dot");
            dot.setVisible(!n.read());
            Label title = Ui.label("Платёж " + Fmt.byn(n.paymentAmount()) + " по счёту " + Fmt.invoiceNo(n.invoiceId()), "notif-title");
            Label sub = Ui.muted(Fmt.dateOf(n.createdAt()) + " · " + n.invoiceStatusName() + " · остаток " + Fmt.money(n.balance()));
            HBox row = new HBox(12, dot, new VBox(2, title, sub));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("notif-row");
            if (n.id().equals(selectedId)) row.getStyleClass().add("selected");
            row.setOnMouseClicked(e -> {
                selectedId = n.id();
                for (Node other : box.getChildren()) other.getStyleClass().remove("selected");
                row.getStyleClass().add("selected");
                showDetails(n);
            });
            box.getChildren().add(row);
        }
        return box;
    }

    private void showDetails(NotificationDto n) {
        GridPane g = new GridPane();
        g.setHgap(24);
        g.setVgap(14);
        g.add(Ui.keyValue("Дата", Fmt.dateOf(n.createdAt())), 0, 0);
        g.add(Ui.keyValue("Счёт", Fmt.invoiceNo(n.invoiceId())), 1, 0);
        g.add(Ui.keyValue("Сумма платежа", Fmt.byn(n.paymentAmount())), 0, 1);
        g.add(Ui.keyValue("Остаток", Fmt.byn(n.balance())), 1, 1);
        Button mark = Ui.primary("Отметить прочитанным", () -> markRead(n));
        mark.setVisible(!n.read());
        mark.setManaged(!n.read());
        details.getChildren().setAll(Ui.cardTitle("Уведомление о платеже"), g,
                Ui.keyValue("Статус счёта", Ui.statusBadge(n.invoiceStatus(), n.invoiceStatusName())), mark);
        if (n.read()) details.getChildren().add(Ui.muted("Прочитано " + Fmt.dateTime(n.readAt())));
    }

    private void markRead(NotificationDto n) {
        Async.act(() -> Api.markRead(n.id()), () -> {
            if (disposed()) return;
            int idx = items.indexOf(n);
            NotificationDto updated = n.asRead(Instant.now());
            if (idx >= 0) items.set(idx, updated);
            listBox.getChildren().setAll(renderList());
            showDetails(updated);
            App.shell().refreshUnread();
        }, Toast::error);
    }
}
