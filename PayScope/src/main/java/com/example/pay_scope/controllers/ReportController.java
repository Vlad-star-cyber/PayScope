package com.example.pay_scope.controllers;

import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.DashboardService;
import com.example.pay_scope.service.dto.Views.DebtReport;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Отчёты (FR-29). */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final DashboardService dashboardService;

    /** Задолженность по клиентам и количество счетов по статусам. */
    @GetMapping("/debt")
    public DebtReport debt(@AuthenticationPrincipal AuthUser actor) {
        return dashboardService.debtReport(actor);
    }
}