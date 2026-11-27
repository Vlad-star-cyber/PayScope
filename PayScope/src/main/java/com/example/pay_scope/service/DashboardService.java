package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Client.ClientRepository;
import com.example.pay_scope.Repositories.Contract.ContractRepository;
import com.example.pay_scope.Repositories.Invoice.InvoiceRepository;
import com.example.pay_scope.Repositories.filter.InvoiceFilter;
import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import com.example.pay_scope.entities.enums.PaymentMethod;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.dto.Views;
import com.example.pay_scope.service.dto.Views.Dashboard;
import com.example.pay_scope.service.dto.Views.DelayBar;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

/** Информационная панель и отчёты: UC-12 (итоги), UC-14, FR-29, FR-33; раздел «Визуализация данных». */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final double GREEN_MAX_DAYS = 4;
    private static final double AMBER_MAX_DAYS = 10;

    private final InvoiceRepository invoiceRepository;
    private final ContractRepository contractRepository;
    private final ClientRepository clientRepository;
    private final RatingService ratingService;
    private final ViewMapper mapper;
    private final Clock clock;

    /** Экран «Дашборд»: показатели, распределение по способам оплаты, топ-5 по задержке, просроченные счета. */
    public Dashboard dashboard(AuthUser actor) {
        Access.requireAdmin(actor);
        LocalDate today = LocalDate.now(clock);

        List<DelayBar> top = invoiceRepository.topClientsByAverageDelay(5).stream()
                .map(s -> new Views.DelayBar(s.clientId(), s.clientName(),
                        Math.round(s.avgDelayDays() * 10) / 10.0, s.paidInvoices(), severity(s.avgDelayDays())))
                .toList();

        return new Dashboard(
                invoiceRepository.sumBalance(InvoiceFilter.none()),
                invoiceRepository.countOverdue(today),
                clientRepository.count(),
                ratingService.averageScore(),
                distribution(),
                top,
                mapper.invoices(invoiceRepository.findOverdue(today, 10)));
    }

    /**
     * UC-14: клиент с договорами разных способов оплаты учитывается в каждой категории;
     * доля вычисляется от суммарного числа вхождений клиентов в категории.
     */
    public List<Views.PaymentMethodShare> paymentMethodDistribution(AuthUser actor) {
        Access.requireAdmin(actor);
        return distribution();
    }

    /** UC-14: список клиентов выбранной категории (кнопка «Список клиентов категории»). */
    public List<Client> clientsByPaymentMethod(AuthUser actor, PaymentMethod method) {
        Access.requireAdmin(actor);
        return clientRepository.findByPaymentMethod(Validation.required(method, "method", "Способ оплаты"));
    }

    /** Отчёт о задолженности: по клиентам и по статусам счетов (FR-29). */
    public Views.DebtReport debtReport(AuthUser actor) {
        Access.requireAdmin(actor);
        var debts = invoiceRepository.debtByClient();
        Map<org.bson.types.ObjectId, String> names = mapper.clientNames(debts.stream().map(d -> d.clientId()).toList());

        List<Views.ClientDebtRow> rows = debts.stream()
                .map(d -> new Views.ClientDebtRow(d.clientId(), names.getOrDefault(d.clientId(), ""),
                        d.totalDebt(), d.unpaidInvoices()))
                .toList();
        BigDecimal total = rows.stream().map(Views.ClientDebtRow::totalDebt).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<InvoiceStatus, Long> byStatus = new EnumMap<>(InvoiceStatus.class);
        for (InvoiceStatus status : InvoiceStatus.values()) {
            byStatus.put(status, invoiceRepository
                    .search(new InvoiceFilter(null, status, null, null), PageRequest.of(0, 1)).getTotalElements());
        }
        return new Views.DebtReport(LocalDate.now(clock), total, rows, byStatus);
    }

    /* ---------- вспомогательные методы ---------- */

    private List<Views.PaymentMethodShare> distribution() {
        Map<PaymentMethod, Long> counts = contractRepository.countClientsByPaymentMethod();
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        List<Views.PaymentMethodShare> result = new ArrayList<>();
        for (PaymentMethod m : PaymentMethod.values()) {
            long c = counts.getOrDefault(m, 0L);
            double share = total == 0 ? 0 : Math.round(c * 1000.0 / total) / 10.0;
            result.add(new Views.PaymentMethodShare(m, m.getField(), c, share));
        }
        return result;
    }

    /** Цвет столбца: до 4 дней – зелёный, свыше 4 до 10 – янтарный, свыше 10 – красный (раздел 3.1). */
    private Views.Severity severity(double avgDelayDays) {
        if (avgDelayDays <= GREEN_MAX_DAYS) return Views.Severity.GREEN;
        if (avgDelayDays <= AMBER_MAX_DAYS) return Views.Severity.AMBER;
        return Views.Severity.RED;
    }
}
