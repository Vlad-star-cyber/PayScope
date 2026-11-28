package com.example.pay_scope.controllers;

import com.example.pay_scope.Repositories.filter.PaymentFilter;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.PaymentService;
import com.example.pay_scope.service.dto.Commands.RegisterPayment;
import com.example.pay_scope.service.dto.Views.PaymentResult;
import com.example.pay_scope.service.dto.Views.PaymentView;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** UC-07 «Регистрировать платёж», UC-16 (FR-13 – FR-20, FR-35). */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Принятый платёж – 201, отклонённый (не прошёл проверку, дубликат, не «Проведён» в банке) – 422.
     * В обоих случаях тело содержит PaymentResult с причиной или итогами пересчёта.
     */
    @PostMapping
    public ResponseEntity<PaymentResult> register(@AuthenticationPrincipal AuthUser actor,
                                                  @RequestBody RegisterPayment command) {
        PaymentResult result = paymentService.register(actor, command);
        return ResponseEntity.status(result.accepted() ? HttpStatus.CREATED : HttpStatus.UNPROCESSABLE_ENTITY)
                .body(result);
    }

    /** Для роли «Клиент» clientId подставляется сервером. */
    @GetMapping
    public Page<PaymentView> list(@AuthenticationPrincipal AuthUser actor,
                                  @RequestParam(required = false) ObjectId clientId,
                                  @RequestParam(required = false) ObjectId invoiceId,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                  @PageableDefault(size = 20) Pageable pageable) {
        return paymentService.list(actor, new PaymentFilter(clientId, invoiceId, from, to), pageable);
    }
}