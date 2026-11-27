package com.example.pay_scope.service.payment;

import java.util.Optional;

/** Звено цепочки обязанностей (UC-08). Порядок звеньев задаётся аннотацией @Order. */
public interface PaymentCheck {
    Optional<PaymentViolation> check(PaymentCheckContext ctx);
}
