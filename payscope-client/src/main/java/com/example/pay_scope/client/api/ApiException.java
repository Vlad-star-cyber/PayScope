package com.example.pay_scope.client.api;

import java.util.Map;

/** Ошибка обращения к серверу: сообщение уже подготовлено сервером на русском языке. */
public class ApiException extends RuntimeException {
    private final int status;
    private final Map<String, String> fieldErrors;

    public ApiException(int status, String message, Map<String, String> fieldErrors) {
        super(message);
        this.status = status;
        this.fieldErrors = fieldErrors == null ? Map.of() : fieldErrors;
    }

    public int status() { return status; }
    public Map<String, String> fieldErrors() { return fieldErrors; }
    public boolean isNetwork() { return status == 0; }
}
