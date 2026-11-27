package com.example.pay_scope.service.payment;

import com.example.pay_scope.entities.enums.JournalReason;

/** Нарушение, найденное звеном цепочки: причина для журнала и текст для пользователя. */
public record PaymentViolation(JournalReason reason, String message) {}
