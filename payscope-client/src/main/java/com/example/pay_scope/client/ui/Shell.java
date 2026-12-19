package com.example.pay_scope.client.ui;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.api.Session;
import com.example.pay_scope.client.screens.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Главное окно: боковое меню, шапка с названием раздела и сведениями о пользователе, область содержимого. */
public final class Shell extends StackPane {

    private record NavItem(String key, String text, Supplier<View> factory) {}

    private final StackPane contentHost = new StackPane();
    private final Label titleLabel = new Label();
    private final StackPane modalLayer = new StackPane();
    private final VBox toastLayer = new VBox(8);
    private final Map<String, HBox> navNodes = new LinkedHashMap<>();
    private final Label unreadBadge = new Label();
    private View current;

    public Shell() {
        List<NavItem> items = new ArrayList<>();
        if (Session.isAdmin()) {
            items.add(new NavItem("dashboard", "Дашборд", DashboardView::new));
            items.add(new NavItem("clients", "Клиенты", ClientsView::new));
            items.add(new NavItem("debt", "Задолженность", () -> new DebtView(null)));
            items.add(new NavItem("payments", "Платежи", PaymentsView::new));
            items.add(new NavItem("ratings", "Рейтинг клиентов", RatingsView::new));
            items.add(new NavItem("report", "Отчёты", ReportView::new));
            items.add(new NavItem("journal", "Журнал ошибок", JournalView::new));
            items.add(new NavItem("users", "Пользователи", UsersView::new));
        } else {
            items.add(new NavItem("myInvoices", "Мои счета", MyInvoicesView::new));
            items.add(new NavItem("myPayments", "Мои платежи", MyPaymentsView::new));
            items.add(new NavItem("myRating", "Мой рейтинг", MyRatingView::new));
            items.add(new NavItem("notifications", "Уведомления", NotificationsView::new));
        }

        BorderPane layout = new BorderPane();
        layout.setLeft(sidebar(items));
        layout.setTop(header());
        ScrollPane scroll = new ScrollPane(contentHost);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("content-scroll");
        contentHost.setAlignment(Pos.TOP_LEFT);
        layout.setCenter(scroll);

        modalLayer.setPickOnBounds(false);
        toastLayer.setPickOnBounds(false);
        toastLayer.setAlignment(Pos.BOTTOM_RIGHT);
        toastLayer.setPadding(new Insets(0, 24, 24, 0));
        StackPane.setAlignment(toastLayer, Pos.BOTTOM_RIGHT);
        toastLayer.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        getChildren().addAll(layout, modalLayer, toastLayer);

        navigate(items.get(0).factory().get());
    }

    private Node sidebar(List<NavItem> items) {
        Label logo = Ui.label("P", "logo-small");
        logo.setAlignment(Pos.CENTER);
        VBox brand = new VBox(0, Ui.label("Расчёты", "brand-name"), Ui.label("с клиентами", "brand-sub"));
        HBox head = new HBox(10, logo, brand);
        head.setAlignment(Pos.CENTER_LEFT);
        head.setPadding(new Insets(16, 14, 18, 14));

        VBox nav = new VBox(6);
        nav.setPadding(new Insets(0, 12, 0, 12));
        for (NavItem it : items) {
            HBox row = new HBox(Ui.label(it.text(), "nav-text"));
            row.getStyleClass().add("nav-item");
            row.setAlignment(Pos.CENTER_LEFT);
            if (it.key().equals("notifications")) {
                unreadBadge.getStyleClass().add("nav-badge");
                unreadBadge.setVisible(false);
                unreadBadge.setManaged(false);
                row.getChildren().addAll(Ui.spacer(), unreadBadge);
            }
            row.setOnMouseClicked(e -> navigate(it.factory().get()));
            navNodes.put(it.key(), row);
            nav.getChildren().add(row);
        }

        VBox foot = new VBox(8,
                footLink("Сменить пароль", () -> ChangePasswordDialog.open()),
                footLink("Выйти", this::logout));
        foot.setPadding(new Insets(14, 18, 18, 18));
        foot.getStyleClass().add("sidebar-foot");

        VBox side = new VBox(head, nav, Ui.spacer(), foot);
        side.getStyleClass().add("sidebar");
        side.setPrefWidth(220);
        side.setMinWidth(220);
        side.setMaxWidth(220);
        return side;
    }

    private Label footLink(String text, Runnable r) {
        Label l = Ui.label(text, "foot-link");
        l.setOnMouseClicked(e -> r.run());
        return l;
    }

    private Node header() {
        titleLabel.getStyleClass().add("header-title");
        Label avatar = Ui.label("", "avatar");
        avatar.setAlignment(Pos.CENTER);
        Label name = Ui.label("", "user-name");
        name.textProperty().bind(Session.displayName());
        avatar.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> Session.displayName().get().isEmpty() ? "" : Session.displayName().get().substring(0, 1).toUpperCase(),
                Session.displayName()));
        VBox user = new VBox(0, name, Ui.label(Session.roleName(), "user-role"));
        HBox right = new HBox(10, avatar, user);
        right.setAlignment(Pos.CENTER_LEFT);
        HBox h = new HBox(titleLabel, Ui.spacer(), right);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("header");
        return h;
    }

    public void navigate(View view) {
        if (current != null) current.dispose();
        current = view;
        titleLabel.setText(view.title());
        navNodes.forEach((k, n) -> {
            n.getStyleClass().remove("active");
            if (k.equals(view.navKey())) n.getStyleClass().add("active");
        });
        Node content = view.build();
        if (content instanceof Region r) {
            r.setPadding(new Insets(20, 24, 24, 24));
        }
        contentHost.getChildren().setAll(content);
        if (!Session.isAdmin()) refreshUnread();
    }

    /** Обновляет счётчик непрочитанных уведомлений в боковом меню (роль «Клиент»). */
    public void refreshUnread() {
        if (Session.isAdmin()) return;
        Async.run(Api::unreadCount, n -> {
            unreadBadge.setText(String.valueOf(n));
            unreadBadge.setVisible(n > 0);
            unreadBadge.setManaged(n > 0);
        }, t -> { });
    }

    private void logout() {
        Async.act(Api::logout, () -> App.showLogin(null), t -> App.showLogin(null));
    }

    public void showModal(Node dim) { modalLayer.getChildren().add(dim); }

    public void hideModal(Node dim) { modalLayer.getChildren().remove(dim); }

    public VBox toastLayer() { return toastLayer; }
}
