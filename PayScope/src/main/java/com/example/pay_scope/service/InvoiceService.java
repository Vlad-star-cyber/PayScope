package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Contract.ContractRepository;
import com.example.pay_scope.Repositories.DealRepository;
import com.example.pay_scope.Repositories.Invoice.InvoiceRepository;
import com.example.pay_scope.Repositories.Payment.PaymentRepository;
import com.example.pay_scope.Repositories.filter.InvoiceFilter;
import com.example.pay_scope.entities.Contract;
import com.example.pay_scope.entities.Deal;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.example.pay_scope.service.dto.Commands.IssueInvoice;
import com.example.pay_scope.service.dto.Views.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** UC-06 «Выставлять счета», UC-12 «Просматривать задолженность и статусы», UC-15 (FR-10, FR-11, FR-28 – FR-30, FR-35). */
@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final DealRepository dealRepository;
    private final ContractRepository contractRepository;
    private final PaymentRepository paymentRepository;
    private final ViewMapper mapper;
    private final AuditService audit;
    private final Clock clock;

    public InvoiceView issue(AuthUser actor, IssueInvoice cmd) {
        Access.requireAdmin(actor);
        Validation.required(cmd, "invoice", "Счёт");
        ObjectId dealId = Validation.required(cmd.dealId(), "dealId", "Сделка");
        Deal deal = dealRepository.findById(dealId)
                .orElseThrow(() -> BusinessException.notFound("Сделка не найдена."));
        Contract contract = contractRepository.findById(deal.getContractId())
                .orElseThrow(() -> BusinessException.notFound("Договор сделки не найден."));

        BigDecimal amount = Validation.positiveMoney(cmd.amount(), "amount", "Сумма обязательства");
        LocalDate issueDate = Validation.required(cmd.issueDate(), "issueDate", "Дата выставления");
        LocalDate dueDate = Validation.required(cmd.dueDate(), "dueDate", "Срок оплаты");
        if (dueDate.isBefore(issueDate)) {
            throw BusinessException.validation("dueDate", "Срок оплаты не может быть раньше даты выставления счёта.");
        }

        // FR-11: новый счёт – «Не оплачен», остаток равен сумме обязательства.
        // clientId дублируется в счёте для отбора по владельцу (NFR-11).
        Invoice invoice = invoiceRepository.save(new Invoice(null, dealId, contract.getClientId(), amount,
                BigDecimal.ZERO.setScale(2), amount, issueDate, dueDate, InvoiceStatus.UNPAID, null, null));
        audit.log(actor, AuditAction.CREATE, "Invoice", invoice.getId(), "Выставлен счёт на сумму " + amount);
        return mapper.invoice(invoice, mapper.clientNames(List.of(invoice.getClientId()))
                .getOrDefault(invoice.getClientId(), ""));
    }

    /**
     * Список счетов с итоговой задолженностью по выбранным фильтрам (FR-28, FR-29).
     * Для роли «Клиент» отбор по клиенту подставляется принудительно.
     */
    public InvoiceList search(AuthUser actor, InvoiceFilter filter, Pageable pageable) {
        ObjectId scope = Access.clientScope(actor);
        InvoiceFilter f = filter == null ? InvoiceFilter.none() : filter;
        if (scope != null) f = new InvoiceFilter(scope, f.status(), f.dueFrom(), f.dueTo());

        Page<Invoice> page = invoiceRepository.search(f, pageable);
        List<InvoiceView> views = mapper.invoices(page.getContent());
        Page<InvoiceView> viewPage = new org.springframework.data.domain.PageImpl<>(
                views, pageable, page.getTotalElements());
        return new InvoiceList(viewPage, invoiceRepository.sumBalance(f));
    }

    /** Карточка счёта с историей платежей (FR-30). */
    public InvoiceCard card(AuthUser actor, ObjectId invoiceId) {
        ObjectId scope = Access.clientScope(actor);
        Invoice invoice = (scope == null
                ? invoiceRepository.findById(invoiceId)
                : invoiceRepository.findByIdAndClientId(invoiceId, scope))
                .orElseThrow(() -> BusinessException.notFound("Счёт не найден."));

        Map<ObjectId, String> names = mapper.clientNames(List.of(invoice.getClientId()));
        String clientName = names.getOrDefault(invoice.getClientId(), "");
        List<PaymentView> payments = paymentRepository.findByInvoiceIdOrderByPaymentDateAsc(invoiceId).stream()
                .map(p -> new PaymentView(p.id(), p.invoiceId(), p.clientId(), clientName,
                        p.bankOperationNumber(), p.amount(), p.paymentDate(), p.createdAt()))
                .toList();
        return new InvoiceCard(mapper.invoice(invoice, clientName), payments);
    }

    /** Сделки договора со счетами – для раздела «Мои счета» и карточки договора. */
    public List<DealWithInvoices> listByContract(AuthUser actor, ObjectId contractId) {
        ObjectId scope = Access.clientScope(actor);
        if (scope != null && contractRepository.findByIdAndClientId(contractId, scope).isEmpty()) {
            throw BusinessException.notFound("Договор не найден.");
        }
        List<Deal> deals = dealRepository.findByContractIdOrderByDateDesc(contractId);
        Map<ObjectId, List<Invoice>> byDeal = invoiceRepository
                .findByDealIdIn(deals.stream().map(Deal::getId).toList()).stream()
                .collect(Collectors.groupingBy(Invoice::getDealId));
        return deals.stream()
                .map(d -> new DealWithInvoices(d, mapper.invoices(byDeal.getOrDefault(d.getId(), List.of()))))
                .toList();
    }

    /**
     * Статус «Просрочен» наступает с течением времени, а не при вводе данных, поэтому его выставляет
     * плановое задание: ежедневно после полуночи и при запуске сервера (догоняет пропущенный запуск).
     */
    @Scheduled(cron = "${app.invoices.overdue-cron:0 5 0 * * *}", zone = "Europe/Minsk")
    @EventListener(ApplicationReadyEvent.class)
    public void refreshOverdueStatuses() {
        long updated = invoiceRepository.markOverdue(LocalDate.now(clock));
        if (updated > 0) log.info("Счетов переведено в статус «Просрочен»: {}", updated);
    }
}
