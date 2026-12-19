package com.example.pay_scope.client.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static com.example.pay_scope.client.model.J.*;

/** Объекты, получаемые от REST API сервера. Идентификаторы ObjectId передаются строками. */
public final class Models {
    private Models() {}

    public record Ref(String code, String name) {
        public static Ref of(JsonNode n) { return new Ref(s(n, "code"), s(n, "name")); }
        @Override public String toString() { return name; }
    }

    public record RatingCat(String code, String name, Integer min, Integer max) {
        public static RatingCat of(JsonNode n) {
            return new RatingCat(s(n, "code"), s(n, "name"), integer(n, "minScore"), integer(n, "maxScore"));
        }
    }

    public record LoginDto(String token, String login, String role, String roleName, String clientId) {
        public static LoginDto of(JsonNode n) {
            return new LoginDto(s(n, "token"), s(n, "login"), s(n, "role"), s(n, "roleName"), s(n, "clientId"));
        }
    }

    public record ClientDto(String id, String name, String unp, String contactPerson, String phone,
                            String email, String address, Instant createdAt) {
        public static ClientDto of(JsonNode n) {
            return new ClientDto(s(n, "id"), s(n, "name"), s(n, "unp"), s(n, "contactPerson"), s(n, "phone"),
                    s(n, "email"), s(n, "address"), inst(n, "createdAt"));
        }
        @Override public String toString() { return name; }
    }

    public record ContractDto(String id, String clientId, String number, LocalDate date, String paymentMethod) {
        public static ContractDto of(JsonNode n) {
            return new ContractDto(s(n, "id"), s(n, "clientId"), s(n, "number"), J.date(n, "date"), s(n, "paymentMethod"));
        }
    }

    public record DealDto(String id, String contractId, LocalDate date, String description) {
        public static DealDto of(JsonNode n) {
            return new DealDto(s(n, "id"), s(n, "contractId"), J.date(n, "date"), s(n, "description"));
        }
    }

    public record InvoiceDto(String id, String dealId, String clientId, String clientName, BigDecimal amount,
                             BigDecimal paidAmount, BigDecimal balance, LocalDate issueDate, LocalDate dueDate,
                             String status, String statusName, LocalDate paidDate, Integer delayDays) {
        public static InvoiceDto of(JsonNode n) {
            return new InvoiceDto(s(n, "id"), s(n, "dealId"), s(n, "clientId"), s(n, "clientName"),
                    dec0(n, "amount"), dec0(n, "paidAmount"), dec0(n, "balance"), date(n, "issueDate"),
                    date(n, "dueDate"), s(n, "status"), s(n, "statusName"), date(n, "paidDate"), integer(n, "delayDays"));
        }
    }

    public record PaymentDto(String id, String invoiceId, String clientId, String clientName,
                             String bankOperationNumber, BigDecimal amount, LocalDate paymentDate, Instant createdAt) {
        public static PaymentDto of(JsonNode n) {
            return new PaymentDto(s(n, "id"), s(n, "invoiceId"), s(n, "clientId"), s(n, "clientName"),
                    s(n, "bankOperationNumber"), dec0(n, "amount"), date(n, "paymentDate"), inst(n, "createdAt"));
        }
    }

    public record InvoiceCardDto(InvoiceDto invoice, List<PaymentDto> payments) {
        public static InvoiceCardDto of(JsonNode n) {
            return new InvoiceCardDto(InvoiceDto.of(n.get("invoice")), list(n, "payments", PaymentDto::of));
        }
    }

    public record DealWithInvoices(DealDto deal, List<InvoiceDto> invoices) {
        public static DealWithInvoices of(JsonNode n) {
            return new DealWithInvoices(DealDto.of(n.get("deal")), list(n, "invoices", InvoiceDto::of));
        }
    }

    public record RatingDto(String clientId, String clientName, int score, String category, String categoryName,
                            Instant calculatedAt, Integer delayedInvoicesCount, Double avgDelayDays) {
        public static RatingDto of(JsonNode n) {
            return new RatingDto(s(n, "clientId"), s(n, "clientName"), i0(n, "score"), s(n, "category"),
                    s(n, "categoryName"), inst(n, "calculatedAt"), integer(n, "delayedInvoicesCount"), dbl(n, "avgDelayDays"));
        }
    }

    public record RatingPoint(Instant calculatedAt, int score) {
        public static RatingPoint of(JsonNode n) { return new RatingPoint(inst(n, "calculatedAt"), i0(n, "score")); }
    }

    public record DelayRecord(String invoiceId, LocalDate dueDate, LocalDate paidDate, Integer delayDays,
                              String status, String statusName) {
        public static DelayRecord of(JsonNode n) {
            return new DelayRecord(s(n, "invoiceId"), date(n, "dueDate"), date(n, "paidDate"), integer(n, "delayDays"),
                    s(n, "status"), s(n, "statusName"));
        }
    }

    public record RatingDetails(RatingDto current, List<RatingPoint> dynamics, List<DelayRecord> delays) {
        public static RatingDetails of(JsonNode n) {
            JsonNode cur = node(n, "current");
            return new RatingDetails(cur == null ? null : RatingDto.of(cur),
                    list(n, "dynamics", RatingPoint::of), list(n, "delays", DelayRecord::of));
        }
    }

    public record NotificationDto(String id, String invoiceId, String paymentId, BigDecimal paymentAmount,
                                  String invoiceStatus, String invoiceStatusName, BigDecimal balance,
                                  boolean read, Instant createdAt, Instant readAt) {
        public static NotificationDto of(JsonNode n) {
            return new NotificationDto(s(n, "id"), s(n, "invoiceId"), s(n, "paymentId"), dec0(n, "paymentAmount"),
                    s(n, "invoiceStatus"), s(n, "invoiceStatusName"), dec0(n, "balance"), bool(n, "read"),
                    inst(n, "createdAt"), inst(n, "readAt"));
        }
        public NotificationDto asRead(Instant at) {
            return new NotificationDto(id, invoiceId, paymentId, paymentAmount, invoiceStatus, invoiceStatusName,
                    balance, true, createdAt, at);
        }
    }

    public record JournalDto(String id, Instant createdAt, String userLogin, String clientName, String invoiceId,
                             String bankOperationNumber, BigDecimal amount, LocalDate paymentDate,
                             String bankResultName, String reason, String reasonName, String reasonText) {
        public static JournalDto of(JsonNode n) {
            return new JournalDto(s(n, "id"), inst(n, "createdAt"), s(n, "userLogin"), s(n, "clientName"),
                    s(n, "invoiceId"), s(n, "bankOperationNumber"), dec(n, "amount"), date(n, "paymentDate"),
                    s(n, "bankResultName"), s(n, "reason"), s(n, "reasonName"), s(n, "reasonText"));
        }
    }

    public record UserDto(String id, String login, String role, String roleName, String clientId, boolean blocked,
                          Instant lockedUntil, Instant lastLoginAt, Instant createdAt) {
        public static UserDto of(JsonNode n) {
            return new UserDto(s(n, "id"), s(n, "login"), s(n, "role"), s(n, "roleName"), s(n, "clientId"),
                    bool(n, "blocked"), inst(n, "lockedUntil"), inst(n, "lastLoginAt"), inst(n, "createdAt"));
        }
    }

    public record MethodShare(String method, String name, long clients, double sharePercent) {
        public static MethodShare of(JsonNode n) {
            return new MethodShare(s(n, "method"), s(n, "name"), lng(n, "clients"), n.path("sharePercent").asDouble());
        }
    }

    public record DelayBar(String clientId, String clientName, double avgDelayDays, long paidInvoices, String severity) {
        public static DelayBar of(JsonNode n) {
            return new DelayBar(s(n, "clientId"), s(n, "clientName"), n.path("avgDelayDays").asDouble(),
                    lng(n, "paidInvoices"), s(n, "severity"));
        }
    }

    public record DashboardDto(BigDecimal totalDebt, long overdueInvoices, long clientsCount, Double averageRating,
                               List<MethodShare> paymentMethods, List<DelayBar> topDelays, List<InvoiceDto> recentOverdue) {
        public static DashboardDto of(JsonNode n) {
            return new DashboardDto(dec0(n, "totalDebt"), lng(n, "overdueInvoices"), lng(n, "clientsCount"),
                    dbl(n, "averageRating"), list(n, "paymentMethods", MethodShare::of),
                    list(n, "topDelays", DelayBar::of), list(n, "recentOverdue", InvoiceDto::of));
        }
    }

    public record DebtRow(String clientId, String clientName, BigDecimal totalDebt, long unpaidInvoices) {
        public static DebtRow of(JsonNode n) {
            return new DebtRow(s(n, "clientId"), s(n, "clientName"), dec0(n, "totalDebt"), lng(n, "unpaidInvoices"));
        }
    }

    public record DebtReportDto(LocalDate asOf, BigDecimal totalDebt, List<DebtRow> rows, Map<String, Long> invoicesByStatus) {
        public static DebtReportDto of(JsonNode n) {
            Map<String, Long> m = new LinkedHashMap<>();
            JsonNode st = node(n, "invoicesByStatus");
            if (st != null) st.fields().forEachRemaining(e -> m.put(e.getKey(), e.getValue().asLong()));
            return new DebtReportDto(date(n, "asOf"), dec0(n, "totalDebt"), list(n, "rows", DebtRow::of), m);
        }
        public long count(String status) { return invoicesByStatus.getOrDefault(status, 0L); }
    }

    public record RatingChange(Integer previousScore, int newScore, String category) {
        public static RatingChange of(JsonNode n) {
            return new RatingChange(integer(n, "previousScore"), i0(n, "newScore"), s(n, "category"));
        }
    }

    public record PaymentResultDto(boolean accepted, String rejectionReason, String message, String paymentId,
                                   String invoiceStatus, BigDecimal balance, LocalDate paidDate, Integer delayDays,
                                   RatingChange ratingChange, boolean notificationCreated) {
        public static PaymentResultDto of(JsonNode n) {
            JsonNode rc = node(n, "ratingChange");
            return new PaymentResultDto(bool(n, "accepted"), s(n, "rejectionReason"), s(n, "message"),
                    s(n, "paymentId"), s(n, "invoiceStatus"), dec(n, "balance"), date(n, "paidDate"),
                    integer(n, "delayDays"), rc == null ? null : RatingChange.of(rc), bool(n, "notificationCreated"));
        }
    }

    /** Страница списка; формат Page сервера читается в прямом и в упакованном (page{...}) виде. */
    public record PageDto<T>(List<T> content, long totalElements, int totalPages, int number, int size) {
        public static <T> PageDto<T> of(JsonNode n, Function<JsonNode, T> mapper) {
            List<T> content = listOf(n.get("content"), mapper);
            JsonNode meta = n.has("totalElements") ? n : n.path("page");
            long total = meta.path("totalElements").asLong(content.size());
            int size = meta.path("size").asInt(Math.max(1, content.size()));
            int pages = meta.has("totalPages") ? meta.get("totalPages").asInt() : (int) Math.ceil(total / (double) size);
            return new PageDto<>(content, total, pages, meta.path("number").asInt(0), size);
        }
    }

    public record InvoiceListDto(PageDto<InvoiceDto> page, BigDecimal totalDebt) {
        public static InvoiceListDto of(JsonNode n) {
            return new InvoiceListDto(PageDto.of(n.get("page"), InvoiceDto::of), dec0(n, "totalDebt"));
        }
    }
}
