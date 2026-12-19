package com.example.pay_scope.client.api;

import com.example.pay_scope.client.model.Models.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.example.pay_scope.client.api.ApiClient.q;

/**
 * Прикладной интерфейс сервера. Все методы блокирующие: вызываются только из фоновых задач (Async).
 * Клиент не содержит бизнес-логики: он передаёт введённые данные и показывает результат, рассчитанный сервером.
 */
public final class Api {
    public static final ApiClient C = new ApiClient(Config.baseUrl());
    private static final int MAX = 100;

    private Api() {}

    /* ---------- вход ---------- */
    public static LoginDto login(String login, String password) {
        ObjectNode b = C.obj().put("login", login).put("password", password);
        return LoginDto.of(C.post("/api/auth/login", b));
    }
    public static void logout() { C.post("/api/auth/logout", null); }
    public static void changePassword(String oldPwd, String newPwd) {
        C.post("/api/auth/change-password", C.obj().put("oldPassword", oldPwd).put("newPassword", newPwd));
    }

    /* ---------- справочники ---------- */
    public static List<Ref> reference(String name) {
        return list(C.get("/api/reference/" + name, null), Ref::of);
    }
    public static List<RatingCat> ratingCategories() {
        return list(C.get("/api/reference/rating-categories", null), RatingCat::of);
    }

    /* ---------- клиенты ---------- */
    public static List<ClientDto> allClients() { return list(C.get("/api/clients/all", null), ClientDto::of); }
    public static ClientDto client(String id) { return ClientDto.of(C.get("/api/clients/" + id, null)); }
    public static ClientDto saveClient(String id, String name, String unp, String contact, String phone,
                                       String email, String address) {
        ObjectNode b = C.obj().put("name", name).put("unp", unp).put("contactPerson", contact)
                .put("phone", phone).put("email", email).put("address", address);
        return ClientDto.of(id == null ? C.post("/api/clients", b) : C.put("/api/clients/" + id, b));
    }
    public static void deleteClient(String id) { C.delete("/api/clients/" + id); }
    public static List<ClientDto> clientsByMethod(String method) {
        return list(C.get("/api/dashboard/payment-methods/" + method + "/clients", null), ClientDto::of);
    }

    /* ---------- договоры, сделки ---------- */
    public static List<ContractDto> contracts(String clientId) {
        return list(C.get("/api/contracts", q("clientId", clientId)), ContractDto::of);
    }
    public static ContractDto contract(String id) { return ContractDto.of(C.get("/api/contracts/" + id, null)); }
    public static ContractDto saveContract(String id, String clientId, String number, LocalDate date, String method) {
        ObjectNode b = C.obj().put("clientId", clientId).put("number", number)
                .put("date", str(date)).put("paymentMethod", method);
        return ContractDto.of(id == null ? C.post("/api/contracts", b) : C.put("/api/contracts/" + id, b));
    }
    public static void deleteContract(String id) { C.delete("/api/contracts/" + id); }

    public static List<DealWithInvoices> dealsWithInvoices(String contractId) {
        return list(C.get("/api/invoices/by-contract/" + contractId, null), DealWithInvoices::of);
    }
    public static DealDto saveDeal(String id, String contractId, LocalDate date, String description) {
        ObjectNode b = C.obj().put("contractId", contractId).put("date", str(date)).put("description", description);
        return DealDto.of(id == null ? C.post("/api/deals", b) : C.put("/api/deals/" + id, b));
    }
    public static void deleteDeal(String id) { C.delete("/api/deals/" + id); }

    /* ---------- счета ---------- */
    public static InvoiceListDto invoices(String clientId, String status, LocalDate dueFrom, LocalDate dueTo,
                                          int page, int size) {
        return InvoiceListDto.of(C.get("/api/invoices",
                q("clientId", clientId, "status", status, "dueFrom", dueFrom, "dueTo", dueTo, "page", page, "size", size)));
    }
    public static InvoiceCardDto invoiceCard(String id) { return InvoiceCardDto.of(C.get("/api/invoices/" + id, null)); }
    public static InvoiceDto issueInvoice(String dealId, BigDecimal amount, LocalDate issue, LocalDate due) {
        ObjectNode b = C.obj().put("dealId", dealId).put("amount", amount)
                .put("issueDate", str(issue)).put("dueDate", str(due));
        return InvoiceDto.of(C.post("/api/invoices", b));
    }

    /* ---------- платежи ---------- */
    public static PageDto<PaymentDto> payments(String clientId, String invoiceId, LocalDate from, LocalDate to,
                                               int page, int size) {
        return PageDto.of(C.get("/api/payments",
                q("clientId", clientId, "invoiceId", invoiceId, "from", from, "to", to, "page", page, "size", size)),
                PaymentDto::of);
    }
    public static List<PaymentDto> allPayments(LocalDate from, LocalDate to) {
        List<PaymentDto> all = new ArrayList<>();
        for (int p = 0; ; p++) {
            PageDto<PaymentDto> pg = payments(null, null, from, to, p, MAX);
            all.addAll(pg.content());
            if (p + 1 >= pg.totalPages()) return all;
        }
    }
    /** Возвращает результат и для принятого (201), и для отклонённого (422) платежа. */
    public static PaymentResultDto registerPayment(String clientId, String invoiceId, String bankOp,
                                                   BigDecimal amount, LocalDate date, String bankResult) {
        ObjectNode b = C.obj();
        if (clientId != null) b.put("clientId", clientId);
        b.put("invoiceId", invoiceId).put("bankOperationNumber", bankOp).put("bankResult", bankResult);
        if (amount != null) b.put("amount", amount);
        if (date != null) b.put("paymentDate", date.toString());
        return PaymentResultDto.of(C.postAllow422("/api/payments", b).body());
    }

    /* ---------- рейтинг ---------- */
    public static List<RatingDto> ratings(Integer min, Integer max, boolean ascending) {
        return list(C.get("/api/ratings", q("minScore", min, "maxScore", max, "ascending", ascending)), RatingDto::of);
    }
    public static RatingDetails ratingDetails(String clientId) {
        return RatingDetails.of(C.get("/api/ratings/clients/" + clientId, null));
    }
    public static RatingDetails myRating() { return RatingDetails.of(C.get("/api/ratings/my", null)); }

    /* ---------- панель, отчёт, журнал ---------- */
    public static DashboardDto dashboard() { return DashboardDto.of(C.get("/api/dashboard", null)); }
    public static DebtReportDto debtReport() { return DebtReportDto.of(C.get("/api/reports/debt", null)); }
    public static PageDto<JournalDto> journal(Instant from, Instant to, String clientId, String reason, int page, int size) {
        return PageDto.of(C.get("/api/bank-journal",
                q("from", from, "to", to, "clientId", clientId, "reason", reason, "page", page, "size", size)),
                JournalDto::of);
    }

    /* ---------- пользователи ---------- */
    public static List<UserDto> allUsers() {
        List<UserDto> all = new ArrayList<>();
        for (int p = 0; ; p++) {
            PageDto<UserDto> pg = PageDto.of(C.get("/api/users", q("page", p, "size", MAX)), UserDto::of);
            all.addAll(pg.content());
            if (p + 1 >= pg.totalPages()) return all;
        }
    }
    public static UserDto createUser(String login, String password, String role, String clientId) {
        ObjectNode b = C.obj().put("login", login).put("password", password).put("role", role);
        if (clientId != null) b.put("clientId", clientId);
        return UserDto.of(C.post("/api/users", b));
    }
    public static void setBlocked(String id, boolean blocked) { C.patch("/api/users/" + id + (blocked ? "/block" : "/unblock")); }
    public static void resetPassword(String id, String temporary) {
        C.post("/api/users/" + id + "/reset-password", C.obj().put("temporaryPassword", temporary));
    }

    /* ---------- уведомления ---------- */
    public static PageDto<NotificationDto> notifications(int page, int size) {
        return PageDto.of(C.get("/api/notifications", q("page", page, "size", size)), NotificationDto::of);
    }
    public static long unreadCount() { return C.get("/api/notifications/unread-count", null).path("count").asLong(0); }
    public static void markRead(String id) { C.patch("/api/notifications/" + id + "/read"); }

    /* ---------- вспомогательные ---------- */
    private static String str(LocalDate d) { return d == null ? null : d.toString(); }

    private static <T> List<T> list(JsonNode arr, java.util.function.Function<JsonNode, T> f) {
        return com.example.pay_scope.client.model.J.listOf(arr, f);
    }
}
