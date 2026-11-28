package com.example.pay_scope.controllers;

import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.enums.PaymentMethod;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.DashboardService;
import com.example.pay_scope.service.dto.Views.Dashboard;
import com.example.pay_scope.service.dto.Views.PaymentMethodShare;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Информационная панель: экран «Дашборд», UC-14 (FR-33). */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public Dashboard dashboard(@AuthenticationPrincipal AuthUser actor) {
        return dashboardService.dashboard(actor);
    }

    @GetMapping("/payment-methods")
    public List<PaymentMethodShare> paymentMethodDistribution(@AuthenticationPrincipal AuthUser actor) {
        return dashboardService.paymentMethodDistribution(actor);
    }

    /** Кнопка «Список клиентов категории». */
    @GetMapping("/payment-methods/{method}/clients")
    public List<Client> clientsByPaymentMethod(@AuthenticationPrincipal AuthUser actor,
                                               @PathVariable PaymentMethod method) {
        return dashboardService.clientsByPaymentMethod(actor, method);
    }
}