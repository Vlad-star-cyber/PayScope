package com.example.pay_scope.service.payment;

import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.service.dto.Commands.RegisterPayment;

import java.time.LocalDate;

/** Данные для проверки платежа. invoice равен null, если счёт с указанным идентификатором не найден. */
public record PaymentCheckContext(RegisterPayment cmd, Invoice invoice, LocalDate today) {}
