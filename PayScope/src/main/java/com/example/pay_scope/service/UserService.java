package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Client.ClientRepository;
import com.example.pay_scope.Repositories.User.UserRepository;
import com.example.pay_scope.entities.User;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.entities.enums.Role;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.dto.Commands;
import com.example.pay_scope.service.dto.Views.UserView;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;

/** UC-02 «Управлять учётными записями» (FR-04, FR-05); смена пароля (NFR-09, NFR-10). */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;
    private final Clock clock;

    public UserView create(AuthUser actor, Commands.CreateUser cmd) {
        Access.requireAdmin(actor);
        Validation.required(cmd, "user", "Учётная запись");
        String login = Validation.requiredText(cmd.login(), "login", "Логин", 50);
        if (login.length() < 3) {
            throw BusinessException.validation("login", "Логин должен содержать не менее 3 символов.");
        }
        checkPassword(cmd.password(), "password");
        Role role = Validation.required(cmd.role(), "role", "Роль");

        ObjectId clientId = null;
        if (role == Role.CLIENT) {
            clientId = Validation.required(cmd.clientId(), "clientId", "Клиент");
            if (!clientRepository.existsById(clientId)) {
                throw BusinessException.validation("clientId", "Выбранный клиент не найден в справочнике клиентов.");
            }
        }
        if (userRepository.existsByLogin(login)) {
            throw BusinessException.validation("login", "Логин «" + login + "» уже занят. Выберите другой логин.");
        }

        User user = new User();
        user.setLogin(login);
        user.setPasswordHash(passwordEncoder.encode(cmd.password()));
        user.setRole(role);
        user.setClientId(clientId);
        user.setBlocked(false);
        user.setFailedAttempts(0);
        user.setCreatedAt(clock.instant());
        user = userRepository.save(user);

        audit.log(actor, AuditAction.CREATE, "User", user.getId(), "Создана учётная запись " + login);
        return toView(user);
    }

    public void setBlocked(AuthUser actor, ObjectId userId, boolean blocked) {
        Access.requireAdmin(actor);
        User user = find(userId);
        if (blocked && user.getId().equals(actor.id())) {
            throw BusinessException.validation("Нельзя заблокировать собственную учётную запись.");
        }
        userRepository.setBlocked(userId, blocked);
        audit.log(actor, AuditAction.UPDATE, "User", userId,
                (blocked ? "Заблокирована" : "Разблокирована") + " учётная запись " + user.getLogin());
    }

    public void resetPassword(AuthUser actor, ObjectId userId, String temporaryPassword) {
        Access.requireAdmin(actor);
        User user = find(userId);
        checkPassword(temporaryPassword, "password");
        userRepository.updatePasswordHash(userId, passwordEncoder.encode(temporaryPassword));
        audit.log(actor, AuditAction.UPDATE, "User", userId, "Сброшен пароль учётной записи " + user.getLogin());
    }

    public void changePassword(AuthUser actor, String oldPassword, String newPassword) {
        User user = find(actor.id());
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw BusinessException.validation("oldPassword", "Текущий пароль указан неверно.");
        }
        checkPassword(newPassword, "newPassword");
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw BusinessException.validation("newPassword", "Новый пароль должен отличаться от текущего.");
        }
        userRepository.updatePasswordHash(user.getId(), passwordEncoder.encode(newPassword));
        audit.log(actor, AuditAction.UPDATE, "User", user.getId(), "Пользователь сменил пароль");
    }

    public Page<UserView> list(AuthUser actor, Pageable pageable) {
        Access.requireAdmin(actor);
        return userRepository.findAll(pageable).map(this::toView);
    }

    private User find(ObjectId id) {
        return userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Учётная запись не найдена."));
    }

    private void checkPassword(String password, String field) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw BusinessException.validation(field,
                    "Пароль должен содержать не менее " + MIN_PASSWORD_LENGTH + " символов.");
        }
    }

    private UserView toView(User u) {
        return new UserView(u.getId(), u.getLogin(), u.getRole(), u.getRole().getField(), u.getClientId(),
                u.isBlocked(), u.getLockedUntil(), u.getLastLoginAt(), u.getCreatedAt());
    }
}
