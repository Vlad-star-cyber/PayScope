package com.example.pay_scope.service.payment;

import com.example.pay_scope.entities.enums.JournalReason;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * UC-08, шаг 4 (FR-17): дата задана и не позже текущей. Нарушение срока оплаты ошибкой не считается –
 * оно учитывается позже при расчёте задержки.
 */
@Component
@Order(40)
public class DateCheck implements PaymentCheck {

    @Override
    public Optional<PaymentViolation> check(PaymentCheckContext ctx) {
        if (ctx.cmd().paymentDate() == null) {
            return fail("Дата платежа не указана.");
        }
        if (ctx.cmd().paymentDate().isAfter(ctx.today())) {
            return fail("Дата платежа не может быть позже текущей даты (" + ctx.today() + ").");
        }
        return Optional.empty();
    }

    private Optional<PaymentViolation> fail(String message) {
        return Optional.of(new PaymentViolation(JournalReason.VALIDATION_FAILED, message));
    }
}
