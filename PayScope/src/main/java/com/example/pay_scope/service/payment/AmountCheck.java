package com.example.pay_scope.service.payment;

import com.example.pay_scope.entities.enums.JournalReason;
import com.example.pay_scope.service.Validation;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/** UC-08, шаг 3 (FR-16, NFR-22): сумма положительна, указана до копейки и не превышает остаток по счёту. */
@Component
@Order(30)
public class AmountCheck implements PaymentCheck {

    @Override
    public Optional<PaymentViolation> check(PaymentCheckContext ctx) {
        BigDecimal amount = ctx.cmd().amount();
        if (amount == null || amount.signum() <= 0) {
            return fail("Сумма платежа должна быть положительной.");
        }
        if (!Validation.hasKopecksPrecision(amount)) {
            return fail("Сумма платежа указывается с точностью до копейки (два знака после запятой).");
        }
        BigDecimal balance = ctx.invoice().getBalance();
        if (amount.compareTo(balance) > 0) {
            return fail("Сумма платежа " + amount.toPlainString() + " превышает остаток задолженности по счёту "
                    + balance.toPlainString() + ". Укажите сумму не более " + balance.toPlainString() + ".");
        }
        return Optional.empty();
    }

    private Optional<PaymentViolation> fail(String message) {
        return Optional.of(new PaymentViolation(JournalReason.VALIDATION_FAILED, message));
    }
}
