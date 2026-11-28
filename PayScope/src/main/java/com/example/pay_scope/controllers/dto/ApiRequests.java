package com.example.pay_scope.controllers.dto;

import com.example.pay_scope.entities.enums.Role;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.Map;

/** Объекты запросов и ответов, существующие только на границе REST API. */
public final class ApiRequests {
    private ApiRequests() {}

    public record LoginRequest(String login, String password) {}

    public record LoginResponse(String token, String login, Role role, String roleName, ObjectId clientId) {}

    public record ChangePasswordRequest(String oldPassword, String newPassword) {}

    public record ResetPasswordRequest(String temporaryPassword) {}

    public record ApiError(Instant timestamp, int status, String error, String message,
                           Map<String, String> fieldErrors) {}
}