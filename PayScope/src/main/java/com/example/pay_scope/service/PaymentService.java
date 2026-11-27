package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.BankOperationJournal.BankOperationJournalRepository;
import com.example.pay_scope.Repositories.Invoice.InvoiceRepository;
import com.example.pay_scope.Repositories.Payment.PaymentRepository;
import com.example.pay_scope.Repositories.filter.PaymentFilter;
import com.example.pay_scope.entities.BankOperationJournalEntry;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.Payment;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.payment.PaymentCheckContext;
import com.example.pay_scope.service.payment.PaymentValidationChain;
import com.example.pay_scope.service.payment.PaymentViolation;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.pay_scope.service.dto.Views.*;
import com.example.pay_scope.service.dto.Commands.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;


/**
 * Основной процесс предметной области: UC-07 «Регистрировать платёж» (FR-13 – FR-20, FR-27).
 * Паттерн «Единица работы»: сохранение платежа, пересчёт счёта, обновление рейтинга и формирование
 * уведомления выполняются в одной транзакции (NFR-05).
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final BankOperationJournalRepository journalRepository;
    private final PaymentValidationChain validationChain;
    private final DebtCalculationService debtCalculation;
    private final RatingService ratingService;
    private final NotificationService notificationService;
    private final AuditService audit;
    private final ViewMapper mapper;
    private final Clock clock;

    /**
     * Отклонённая операция – штатный результат: запись в журнал фиксируется, исключение не выбрасывается,
     * иначе откат транзакции удалил бы запись журнала. Исключение (и откат) – только при техническом сбое.
     * При конфликте записи в MongoDB (одновременные платежи по одному счёту) клиент повторяет запрос.
     */
    @Transactional
    public PaymentResult register(AuthUser actor, RegisterPayment cmd) {
        Access.requireAdmin(actor);
        RegisterPayment normalized = normalize(cmd);
        LocalDate today = LocalDate.now(clock);
        Instant now = clock.instant();

        Invoice invoice = invoiceRepository.findById(normalized.invoiceId()).orElse(null);
        PaymentViolation violation = validationChain
                .validate(new PaymentCheckContext(normalized, invoice, today)).orElse(null);

        if (violation != null) {
            writeJournal(actor, normalized, invoice, violation, now);
            return PaymentResult.rejected(violation.reason(), violation.message());
        }

        Payment payment = paymentRepository.save(new Payment(null, invoice.getId(), invoice.getClientId(),
                normalized.bankOperationNumber(), normalized.amount(), normalized.paymentDate(), actor.id(), now));

        // FR-21 – FR-24: пересчёт по всем платежам счёта, включая новый (чтение в той же транзакции)
        List<Payment> all = paymentRepository.findByInvoiceIdOrderByPaymentDateAsc(invoice.getId());
        debtCalculation.recalculate(invoice, all, today);
        invoiceRepository.save(invoice);

        // UC-10: рейтинг обновляется только при полном погашении (до этого задержка не определена)
        RatingChange change = invoice.getStatus() == InvoiceStatus.PAID
                ? ratingService.recalculate(invoice.getClientId()).orElse(null)
                : null;

        notificationService.createForPayment(payment, invoice);
        audit.log(actor, AuditAction.CREATE, "Payment", payment.id(),
                "Платёж " + payment.amount() + " по счёту " + invoice.getId()
                        + ", операция банка " + payment.bankOperationNumber());

        return PaymentResult.accepted(payment.id(), invoice.getStatus(), invoice.getBalance(),
                invoice.getPaidDate(), invoice.getDelayDays(), change);
    }

    /** Список платежей; для роли «Клиент» отбор по клиенту подставляется принудительно (FR-35). */
    public Page<PaymentView> list(AuthUser actor, PaymentFilter filter, Pageable pageable) {
        ObjectId scope = Access.clientScope(actor);
        PaymentFilter f = filter == null ? new PaymentFilter(null, null, null, null) : filter;
        if (scope != null) f = new PaymentFilter(scope, f.invoiceId(), f.from(), f.to());

        Page<Payment> page = paymentRepository.search(f, pageable);
        Map<ObjectId, String> names = mapper.clientNames(page.getContent().stream().map(Payment::clientId).toList());
        return page.map(p -> new PaymentView(p.id(), p.invoiceId(), p.clientId(),
                names.getOrDefault(p.clientId(), ""), p.bankOperationNumber(), p.amount(),
                p.paymentDate(), p.createdAt()));
    }

    /* ---------- вспомогательные методы ---------- */

    /** Структурные ошибки формы (не заполнено поле) возвращаются как ошибка ввода и в журнал не пишутся. */
    private RegisterPayment normalize(RegisterPayment cmd) {
        Validation.required(cmd, "payment", "Платёж");
        ObjectId invoiceId = Validation.required(cmd.invoiceId(), "invoiceId", "Счёт");
        var bankResult = Validation.required(cmd.bankResult(), "bankResult", "Результат платежа");
        String number = Validation.requiredText(cmd.bankOperationNumber(), "bankOperationNumber",
                "Номер операции банка", 50);
        // масштаб 2 – только если сумма допустима до копейки; иначе значение остаётся как есть и отклоняется AmountCheck
        BigDecimal amount = cmd.amount();
        if (amount != null && Validation.hasKopecksPrecision(amount)) amount = amount.setScale(2);
        return new RegisterPayment(cmd.clientId(), invoiceId, number, amount, cmd.paymentDate(), bankResult);
    }

    /** UC-08 / FR-20: операция, не принятая в учёт, фиксируется в журнале банковских операций. */
    private void writeJournal(AuthUser actor, RegisterPayment cmd, Invoice invoice,
                              PaymentViolation violation, Instant now) {
        ObjectId clientId = invoice != null ? invoice.getClientId() : cmd.clientId();
        String text = violation.message().length() <= 300
                ? violation.message() : violation.message().substring(0, 300);
        journalRepository.save(new BankOperationJournalEntry(null, now, actor.id(), clientId, cmd.invoiceId(),
                cmd.bankOperationNumber(), cmd.amount(), cmd.paymentDate(), cmd.bankResult(),
                violation.reason(), text));
    }
}

