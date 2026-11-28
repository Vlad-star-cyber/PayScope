package com.example.pay_scope.controllers;

import com.example.pay_scope.controllers.dto.ApiRequests.ApiError;
import com.example.pay_scope.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Map;

/** Единое преобразование исключений в JSON-ответ; сообщения указывают причину и способ исправления (NFR-17). */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> business(BusinessException e) {
        HttpStatus status = switch (e.getType()) {
            case VALIDATION -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case LOCKED -> HttpStatus.LOCKED;
        };
        return body(status, e.getMessage(), e.getFieldErrors());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> malformed(Exception e) {
        return body(HttpStatus.BAD_REQUEST,
                "Некорректный формат запроса. Проверьте типы и формат значений (даты – ГГГГ-ММ-ДД, суммы – числа).",
                Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception e) {
        log.error("Необработанная ошибка", e);
        return body(HttpStatus.INTERNAL_SERVER_ERROR,
                "Внутренняя ошибка сервера. Изменения не сохранены, повторите операцию.", Map.of());
    }

    private ResponseEntity<ApiError> body(HttpStatus status, String message, Map<String, String> fields) {
        return ResponseEntity.status(status)
                .body(new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message, fields));
    }
}