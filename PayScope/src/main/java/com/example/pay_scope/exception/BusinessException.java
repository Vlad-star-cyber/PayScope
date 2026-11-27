package com.example.pay_scope.exception;

import lombok.Getter;

import java.util.Map;

@Getter
public class BusinessException extends RuntimeException {

    public enum Type { VALIDATION, NOT_FOUND, CONFLICT, FORBIDDEN, UNAUTHORIZED, LOCKED }

    private final Type type;
    private final Map<String, String> fieldErrors;

    private BusinessException(Type type, String message, Map<String, String> fieldErrors) {
        super(message);
        this.type = type;
        this.fieldErrors = fieldErrors;
    }

    public static BusinessException validation(String message) {
        return new BusinessException(Type.VALIDATION, message, Map.of());
    }
    public static BusinessException validation(String field, String message) {
        return new BusinessException(Type.VALIDATION, message, Map.of(field, message));
    }
    public static BusinessException notFound(String message) {
        return new BusinessException(Type.NOT_FOUND, message, Map.of());
    }
    public static BusinessException conflict(String message) {
        return new BusinessException(Type.CONFLICT, message, Map.of());
    }
    public static BusinessException forbidden(String message) {
        return new BusinessException(Type.FORBIDDEN, message, Map.of());
    }
    public static BusinessException unauthorized(String message) {
        return new BusinessException(Type.UNAUTHORIZED, message, Map.of());
    }
    public static BusinessException locked(String message) {
        return new BusinessException(Type.LOCKED, message, Map.of());
    }
}
