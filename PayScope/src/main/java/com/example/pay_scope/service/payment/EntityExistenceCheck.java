package com.example.pay_scope.service.payment;

import com.example.pay_scope.Repositories.Client.ClientRepository;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.enums.JournalReason;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** UC-08, шаг 2 (FR-15): клиент и счёт существуют, счёт принадлежит клиенту. */
@Component
@Order(20)
@RequiredArgsConstructor
public class EntityExistenceCheck implements PaymentCheck {

    private final ClientRepository clientRepository;

    @Override
    public Optional<PaymentViolation> check(PaymentCheckContext ctx) {
        Invoice invoice = ctx.invoice();
        if (invoice == null) return fail("Счёт не найден. Выберите счёт из списка.");
        if (!clientRepository.existsById(invoice.getClientId())) return fail("Клиент счёта не найден.");
        if (ctx.cmd().clientId() != null && !ctx.cmd().clientId().equals(invoice.getClientId())) {
            return fail("Выбранный счёт не принадлежит указанному клиенту. Выберите счёт этого клиента.");
        }
        return Optional.empty();
    }

    private Optional<PaymentViolation> fail(String message) {
        return Optional.of(new PaymentViolation(JournalReason.VALIDATION_FAILED, message));
    }
}
