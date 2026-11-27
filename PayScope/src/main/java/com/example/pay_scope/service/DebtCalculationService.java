package com.example.pay_scope.service;

import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.Payment;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/**
 * Модуль «Расчёт задолженности» (NFR-24): единственное место, где заданы правила определения
 * остатка, статуса счёта, даты полного погашения и задержки оплаты (FR-21 – FR-24).
 * Не обращается к базе данных, поэтому легко проверяется модульными тестами.
 */
@Service
public class DebtCalculationService {

    public BigDecimal totalPaid(List<Payment> payments) {
        return payments.stream().map(Payment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** FR-22: «Оплачен» при нулевом остатке; «Просрочен» при остатке и истёкшем сроке; иначе «Частично оплачен»/«Не оплачен». */
    public InvoiceStatus determineStatus(BigDecimal paid, BigDecimal balance, LocalDate dueDate, LocalDate today) {
        if (balance.signum() <= 0) return InvoiceStatus.PAID;
        if (dueDate.isBefore(today)) return InvoiceStatus.OVERDUE;
        return paid.signum() > 0 ? InvoiceStatus.PARTIALLY_PAID : InvoiceStatus.UNPAID;
    }

    /** FR-24: задержка в календарных днях; >0 просрочка, 0 в срок, <0 досрочная оплата. */
    public int delayDays(LocalDate dueDate, LocalDate paidDate) {
        return (int) ChronoUnit.DAYS.between(dueDate, paidDate);
    }

    /** Текущая просрочка неоплаченного счёта на дату просмотра. */
    public int currentOverdueDays(LocalDate dueDate, LocalDate today) {
        return Math.max(0, (int) ChronoUnit.DAYS.between(dueDate, today));
    }

    /**
     * Пересчитывает остаток, статус, дату погашения и задержку по полному списку платежей счёта
     * (FR-21, FR-23). Датой погашения считается наибольшая дата платежа, поэтому результат не зависит
     * от порядка внесения платежей.
     */
    public void recalculate(Invoice invoice, List<Payment> payments, LocalDate today) {
        BigDecimal paid = totalPaid(payments);
        BigDecimal balance = invoice.getAmount().subtract(paid);
        if (balance.signum() < 0) {
            throw new IllegalStateException("Сумма платежей превышает сумму счёта " + invoice.getId());
        }
        invoice.setPaidAmount(paid);
        invoice.setBalance(balance);
        invoice.setStatus(determineStatus(paid, balance, invoice.getDueDate(), today));

        if (balance.signum() == 0) {
            LocalDate paidDate = payments.stream().map(Payment::paymentDate)
                    .max(Comparator.naturalOrder()).orElseThrow();
            invoice.setPaidDate(paidDate);
            invoice.setDelayDays(delayDays(invoice.getDueDate(), paidDate));
        } else {
            invoice.setPaidDate(null);
            invoice.setDelayDays(null);
        }
    }
}
