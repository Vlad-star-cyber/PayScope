package com.example.pay_scope.client.api;

import com.example.pay_scope.client.model.Models.LoginDto;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** Данные текущего сеанса: токен доступа и сведения о пользователе. */
public final class Session {
    private static LoginDto user;
    private static final StringProperty DISPLAY_NAME = new SimpleStringProperty("");

    private Session() {}

    public static void start(LoginDto u) {
        user = u;
        DISPLAY_NAME.set(u.login());
    }

    public static void clear() {
        user = null;
        DISPLAY_NAME.set("");
    }

    public static boolean active() { return user != null; }
    public static String token() { return user == null ? null : user.token(); }
    public static String login() { return user == null ? "" : user.login(); }
    public static String roleName() { return user == null ? "" : user.roleName(); }
    public static String clientId() { return user == null ? null : user.clientId(); }
    public static boolean isAdmin() { return user != null && "ADMIN".equals(user.role()); }
    public static StringProperty displayName() { return DISPLAY_NAME; }
}
