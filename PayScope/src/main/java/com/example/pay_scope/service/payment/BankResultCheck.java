package com.example.pay_scope.service.payment;

import com.example.pay_scope.entities.enums.JournalReason;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** UC-08, шаг 1: результат платежа по выписке банка должен быть «Проведён». */
@Component
@Order(10)
public class BankResultCheck implements PaymentCheck {

    @Override
    public Optional<PaymentViolation> check(PaymentCheckContext ctx) {
        return switch (ctx.cmd().bankResult()) {
            case PROCESSED -> Optional.empty();
            case REJECTED -> Optional.of(new PaymentViolation(JournalReason.BANK_REJECTED,
                    "Платёж отклонён банком и в расчётах не учитывается."));
            case PENDING -> Optional.of(new PaymentViolation(JournalReason.BANK_PENDING,
                    "Платёж находится в обработке у банка. Внесите его после получения итогового результата в следующей выписке."));
        };
    }
}
