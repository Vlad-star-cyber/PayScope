package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.User.UserRepository;
import com.example.pay_scope.entities.User;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * UC-01 «Войти в систему» (FR-01 – FR-03). Сервис проверяет учётные данные и блокировки;
 * выдачу токена доступа выполняет слой API по возвращённому AuthUser.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID = "Неверный логин или пароль. Проверьте введённые данные и повторите ввод.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;
    private final Clock clock;

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;
    @Value("${app.security.lock-minutes:15}")
    private int lockMinutes;

    public AuthUser authenticate(String login, String password) {
        String normalized = login == null ? "" : login.trim();
        User user = userRepository.findByLogin(normalized).orElse(null);
        if (user == null) {
            audit.log(null, normalized, AuditAction.LOGIN_FAILED, "User", null, "Неизвестный логин");
            throw BusinessException.unauthorized(INVALID);
        }

        Instant now = clock.instant();
        if (user.isBlocked()) {
            audit.log(user.getId(), user.getLogin(), AuditAction.LOGIN_FAILED, "User", user.getId(),
                    "Вход заблокированной учётной записи");
            throw BusinessException.forbidden(
                    "Учётная запись заблокирована администратором. Обратитесь к администратору системы.");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw BusinessException.locked(lockedMessage(now, user.getLockedUntil()));
        }

        if (password == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            int attempts = userRepository.incrementFailedAttempts(user.getId());
            if (attempts >= maxFailedAttempts) {
                Instant until = now.plus(Duration.ofMinutes(lockMinutes));
                userRepository.lockUntil(user.getId(), until);
                audit.log(user.getId(), user.getLogin(), AuditAction.LOGIN_FAILED, "User", user.getId(),
                        "Превышено число попыток входа, вход заблокирован на " + lockMinutes + " мин.");
                throw BusinessException.locked(lockedMessage(now, until));
            }
            audit.log(user.getId(), user.getLogin(), AuditAction.LOGIN_FAILED, "User", user.getId(),
                    "Неверный пароль, попытка " + attempts);
            throw BusinessException.unauthorized(INVALID);
        }

        userRepository.registerSuccessfulLogin(user.getId(), now);
        AuthUser principal = new AuthUser(user.getId(), user.getLogin(), user.getRole(), user.getClientId());
        audit.log(principal, AuditAction.LOGIN, "User", user.getId(), "Вход в систему");
        return principal;
    }

    public void logout(AuthUser actor) {
        audit.log(actor, AuditAction.LOGOUT, "User", actor.id(), "Выход из системы");
    }

    private String lockedMessage(Instant now, Instant until) {
        long minutes = Duration.between(now, until).toMinutes() + 1;
        return "Вход временно заблокирован из-за нескольких неудачных попыток. Повторите через " + minutes + " мин.";
    }
}
