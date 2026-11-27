package com.example.pay_scope.service.payment;

import com.example.pay_scope.Repositories.Payment.PaymentRepository;
import com.example.pay_scope.entities.enums.JournalReason;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * UC-08, шаг 5 (FR-18): платёж не повторяет внесённый ранее – ни по номеру операции банка (UC-08),
 * ни по сочетанию «клиент, счёт, сумма, дата» (FR-18).
 */
@Component
@Order(50)
@RequiredArgsConstructor
public class DuplicateCheck implements PaymentCheck {

    private final PaymentRepository paymentRepository;

    @Override
    public Optional<PaymentViolation> check(PaymentCheckContext ctx) {
        var cmd = ctx.cmd();
        if (paymentRepository.existsByBankOperationNumber(cmd.bankOperationNumber())) {
            return duplicate("Операция банка с номером «" + cmd.bankOperationNumber() + "» уже зарегистрирована.");
        }
        if (paymentRepository.existsByClientIdAndInvoiceIdAndAmountAndPaymentDate(
                ctx.invoice().getClientId(), ctx.invoice().getId(), cmd.amount(), cmd.paymentDate())) {
            return duplicate("Платёж по этому счёту с той же суммой и датой уже внесён ранее.");
        }
        return Optional.empty();
    }

    private Optional<PaymentViolation> duplicate(String message) {
        return Optional.of(new PaymentViolation(JournalReason.DUPLICATE, message));
    }
}
