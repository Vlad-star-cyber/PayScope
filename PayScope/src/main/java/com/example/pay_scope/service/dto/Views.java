package com.example.pay_scope.service.dto;

import com.example.pay_scope.entities.Deal;
import com.example.pay_scope.entities.enums.*;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Выходные объекты передачи данных: формат JSON не зависит от схемы базы данных. */
public final class Views {
    private Views() {}

    public enum Severity { GREEN, AMBER, RED }

    public record UserView(ObjectId id, String login, Role role, String roleName, ObjectId clientId,
                           boolean blocked, Instant lockedUntil, Instant lastLoginAt, Instant createdAt) {}

    public record ReferenceView(String code, String name) {}

    public record RatingCategoryView(String code, String name, Integer minScore, Integer maxScore) {}

    public record InvoiceView(ObjectId id, ObjectId dealId, ObjectId clientId, String clientName,
                              BigDecimal amount, BigDecimal paidAmount, BigDecimal balance,
                              LocalDate issueDate, LocalDate dueDate,
                              InvoiceStatus status, String statusName,
                              LocalDate paidDate, Integer delayDays) {}

    public record InvoiceList(Page<InvoiceView> page, BigDecimal totalDebt) {}

    public record PaymentView(ObjectId id, ObjectId invoiceId, ObjectId clientId, String clientName,
                              String bankOperationNumber, BigDecimal amount,
                              LocalDate paymentDate, Instant createdAt) {}

    public record InvoiceCard(InvoiceView invoice, List<PaymentView> payments) {}

    public record DealWithInvoices(Deal deal, List<InvoiceView> invoices) {}

    public record RatingChange(Integer previousScore, int newScore, RatingCategory category) {}

    /** Результат регистрации платежа; отклонение – штатный результат, а не исключение. */
    public record PaymentResult(boolean accepted, JournalReason rejectionReason, String message,
                                ObjectId paymentId, InvoiceStatus invoiceStatus, BigDecimal balance,
                                LocalDate paidDate, Integer delayDays, RatingChange ratingChange,
                                boolean notificationCreated) {

        public static PaymentResult rejected(JournalReason reason, String message) {
            return new PaymentResult(false, reason, message, null, null, null, null, null, null, false);
        }

        public static PaymentResult accepted(ObjectId paymentId, InvoiceStatus status, BigDecimal balance,
                                             LocalDate paidDate, Integer delayDays, RatingChange change) {
            return new PaymentResult(true, null, "Платёж зарегистрирован.", paymentId, status, balance,
                    paidDate, delayDays, change, true);
        }
    }

    public record RatingView(ObjectId clientId, String clientName, int score,
                             RatingCategory category, String categoryName, Instant calculatedAt,
                             Integer delayedInvoicesCount, Double avgDelayDays) {}

    public record RatingPoint(Instant calculatedAt, int score) {}

    public record DelayRecord(ObjectId invoiceId, LocalDate dueDate, LocalDate paidDate, Integer delayDays,
                              InvoiceStatus status, String statusName) {}

    public record RatingDetails(RatingView current, List<RatingPoint> dynamics, List<DelayRecord> delays) {}

    public record NotificationView(ObjectId id, ObjectId invoiceId, ObjectId paymentId, BigDecimal paymentAmount,
                                   InvoiceStatus invoiceStatus, String invoiceStatusName, BigDecimal balance,
                                   boolean read, Instant createdAt, Instant readAt) {}

    public record JournalView(ObjectId id, Instant createdAt, ObjectId userId, String userLogin,
                              ObjectId clientId, String clientName, ObjectId invoiceId,
                              String bankOperationNumber, BigDecimal amount, LocalDate paymentDate,
                              BankResult bankResult, String bankResultName,
                              JournalReason reason, String reasonName, String reasonText) {}

    public record PaymentMethodShare(PaymentMethod method, String name, long clients, double sharePercent) {}

    public record DelayBar(ObjectId clientId, String clientName, double avgDelayDays,
                           long paidInvoices, Severity severity) {}

    public record Dashboard(BigDecimal totalDebt, long overdueInvoices, long clientsCount, Double averageRating,
                            List<PaymentMethodShare> paymentMethods, List<DelayBar> topDelays,
                            List<InvoiceView> recentOverdue) {}

    public record ClientDebtRow(ObjectId clientId, String clientName, BigDecimal totalDebt, long unpaidInvoices) {}

    public record DebtReport(LocalDate asOf, BigDecimal totalDebt, List<ClientDebtRow> rows,
                             Map<InvoiceStatus, Long> invoicesByStatus) {}
}
