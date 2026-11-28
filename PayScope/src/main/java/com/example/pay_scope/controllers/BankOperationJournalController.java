package com.example.pay_scope.controllers;

import com.example.pay_scope.Repositories.filter.JournalFilter;
import com.example.pay_scope.entities.enums.BankResult;
import com.example.pay_scope.entities.enums.JournalReason;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.BankOperationJournalService;
import com.example.pay_scope.service.dto.Views.JournalView;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/** UC-11 «Просматривать журнал банковских операций» (FR-34). */
@RestController
@RequestMapping("/api/bank-journal")
@RequiredArgsConstructor
public class BankOperationJournalController {

    private final BankOperationJournalService journalService;

    @GetMapping
    public Page<JournalView> search(@AuthenticationPrincipal AuthUser actor,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                                    @RequestParam(required = false) ObjectId clientId,
                                    @RequestParam(required = false) JournalReason reason,
                                    @RequestParam(required = false) BankResult bankResult,
                                    @PageableDefault(size = 20) Pageable pageable) {
        return journalService.search(actor, new JournalFilter(from, to, clientId, reason, bankResult), pageable);
    }
}