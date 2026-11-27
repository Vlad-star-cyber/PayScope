package com.example.pay_scope.service.payment;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Паттерн «Цепочка обязанностей». Spring внедряет все реализации PaymentCheck в порядке @Order;
 * цепочка останавливается на первом нарушении. Состав и порядок проверок меняются без правки PaymentService.
 */
@Component
public class PaymentValidationChain {

    private final List<PaymentCheck> checks;

    public PaymentValidationChain(List<PaymentCheck> checks) {
        this.checks = checks;
    }

    public Optional<PaymentViolation> validate(PaymentCheckContext ctx) {
        for (PaymentCheck check : checks) {
            Optional<PaymentViolation> violation = check.check(ctx);
            if (violation.isPresent()) return violation;
        }
        return Optional.empty();
    }
}
