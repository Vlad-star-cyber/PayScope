package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.api.Session;
import com.example.pay_scope.client.model.Models.ClientDto;
import com.example.pay_scope.client.model.Models.Ref;
import com.example.pay_scope.client.model.Models.UserDto;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Экран «Учётные записи пользователей» (UC-02): создание, блокировка, сброс пароля. */
public final class UsersView extends View {
    private static final int SIZE = 10;

    private record Data(List<UserDto> users, List<ClientDto> clients) {}

    private final TextField search = new TextField();
    private final ComboBox<Choice<Ref>> role = Ui.choices("Роль: все", Refs.roles(), Ref::name);
    private final VBox host = new VBox();
    private List<UserDto> users = List.of();
    private List<ClientDto> clients = List.of();
    private Map<String, String> clientNames = new HashMap<>();
    private DataTable table;
    private Pager pager;
    private int page;

    @Override public String title() { return "Учётные записи пользователей"; }
    @Override public String navKey() { return "users"; }

    @Override
    public Node build() {
        search.setPromptText("Поиск по логину");
        search.setFocusTraversable(false);
        search.setPrefWidth(340);
        search.textProperty().addListener((o, a, b) -> { page = 0; refresh(); });
        role.valueProperty().addListener((o, a, b) -> { page = 0; refresh(); });
        HBox bar = Ui.row(10, search, role, Ui.spacer(),
                Ui.primary("+ Создать учётную запись", () -> UserFormDialog.open(clients, this::reload)));
        reload();
        return new VBox(14, bar, host);
    }

    private void reload() {
        load(host, () -> new Data(Api.allUsers(), Api.allClients()), d -> {
            users = d.users();
            clients = d.clients();
            clientNames = new HashMap<>();
            for (ClientDto c : clients) clientNames.put(c.id(), c.name());
            table = new DataTable(Col.left("Логин", 1.4), Col.left("Роль", 1.5), Col.left("Связанный клиент", 2),
                    Col.left("Статус", 1.2), Col.left("Последний вход", 1.5), Col.left("Действия", 2.2));
            pager = new Pager(p -> { page = p; refresh(); });
            VBox card = new VBox(table, pager);
            card.getStyleClass().add("table-card");
            refresh();
            return card;
        });
    }

    private void refresh() {
        if (table == null) return;
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        Ref r = Ui.value(role);
        List<UserDto> filtered = users.stream()
                .filter(u -> q.isEmpty() || u.login().toLowerCase().contains(q))
                .filter(u -> r == null || r.code().equals(u.role())).toList();
        int pages = Math.max(1, (int) Math.ceil(filtered.size() / (double) SIZE));
        page = Math.min(page, pages - 1);
        List<UserDto> slice = filtered.subList(page * SIZE, Math.min(filtered.size(), (page + 1) * SIZE));
        table.clear();
        if (slice.isEmpty()) table.showEmpty("Учётные записи не найдены");
        for (UserDto u : slice) {
            boolean self = u.login().equals(Session.login());
            Object blockLink = self ? Ui.muted("") : null;
            var actions = self
                    ? Ui.actions(Ui.link("Пароль", () -> resetPassword(u)))
                    : Ui.actions(Ui.link(u.blocked() ? "Разблокировать" : "Блокировать", () -> toggleBlock(u)),
                            Ui.link("Пароль", () -> resetPassword(u)));
            table.addRow(new Object[]{DataTable.bold(u.login()),
                    Ui.badge(u.roleName() == null ? u.role() : u.roleName().replace(" системы", ""),
                            "ADMIN".equals(u.role()) ? "blue" : "teal"),
                    u.clientId() == null ? "—" : clientNames.getOrDefault(u.clientId(), "—"),
                    u.blocked() ? Ui.badge("Заблокирована", "red") : Ui.badge("Активна", "green"),
                    Fmt.dateTime(u.lastLoginAt()), actions}, null);
        }
        pager.update(filtered.size(), page, SIZE, slice.size());
    }

    private void toggleBlock(UserDto u) {
        boolean block = !u.blocked();
        Modal.confirm(block ? "Блокировка учётной записи" : "Разблокировка учётной записи",
                (block ? "Заблокировать" : "Разблокировать") + " учётную запись «" + u.login() + "»?",
                block ? "Блокировать" : "Разблокировать", block, () ->
                        Async.act(() -> Api.setBlocked(u.id(), block), () -> {
                            Toast.info(block ? "Учётная запись заблокирована." : "Учётная запись разблокирована.");
                            reload();
                        }, Toast::error));
    }

    private void resetPassword(UserDto u) {
        PasswordField pwd = new PasswordField();
        Form form = new Form();
        Field f = form.add("temporaryPassword", new Field("Временный пароль *", pwd));
        VBox body = new VBox(12, Ui.muted("Новый пароль для учётной записи «" + u.login() + "»"), f.box,
                Ui.muted("Минимальная длина пароля — 8 символов"), form.general());
        Modal[] h = new Modal[1];
        Button save = Ui.primary("Сохранить", () -> { });
        save.setOnAction(e -> {
            form.clearErrors();
            if (pwd.getText().length() < 8) { f.error("Пароль должен содержать не менее 8 символов."); return; }
            save.setDisable(true);
            Async.act(() -> Api.resetPassword(u.id(), pwd.getText()), () -> {
                h[0].close();
                Toast.info("Пароль сброшен.");
            }, t -> {
                save.setDisable(false);
                form.apply(t);
            });
        });
        h[0] = Modal.open("Сброс пароля", 460, body, Modal.cancelButton(h), save);
    }
}
