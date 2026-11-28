package com.example.pay_scope.controllers;

import com.example.pay_scope.Repositories.filter.InvoiceFilter;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.InvoiceService;
import com.example.pay_scope.service.dto.Commands.IssueInvoice;
import com.example.pay_scope.service.dto.Views.DealWithInvoices;
import com.example.pay_scope.service.dto.Views.InvoiceCard;
import com.example.pay_scope.service.dto.Views.InvoiceList;
import com.example.pay_scope.service.dto.Views.InvoiceView;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** UC-06 «Выставлять счета», UC-12, UC-15 (FR-10, FR-11, FR-28 – FR-30, FR-35). */
@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    /** Список счетов с итоговой задолженностью по фильтрам. Для роли «Клиент» clientId подставляется сервером. */
    @GetMapping
    public InvoiceList search(@AuthenticationPrincipal AuthUser actor,
                              @RequestParam(required = false) ObjectId clientId,
                              @RequestParam(required = false) InvoiceStatus status,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
                              @PageableDefault(size = 20) Pageable pageable) {
        return invoiceService.search(actor, new InvoiceFilter(clientId, status, dueFrom, dueTo), pageable);
    }

    /** Карточка счёта с историей платежей. */
    @GetMapping("/{id}")
    public InvoiceCard card(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        return invoiceService.card(actor, id);
    }

    /** Сделки договора со счетами – карточка договора и раздел «Мои счета». */
    @GetMapping("/by-contract/{contractId}")
    public List<DealWithInvoices> listByContract(@AuthenticationPrincipal AuthUser actor,
                                                 @PathVariable ObjectId contractId) {
        return invoiceService.listByContract(actor, contractId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceView issue(@AuthenticationPrincipal AuthUser actor, @RequestBody IssueInvoice command) {
        return invoiceService.issue(actor, command);
    }
}