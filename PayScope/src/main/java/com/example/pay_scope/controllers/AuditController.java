package com.example.pay_scope.controllers;

import com.example.pay_scope.entities.AuditLogEntry;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Журнал входов и изменений данных (NFR-14). */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    public Page<AuditLogEntry> list(@AuthenticationPrincipal AuthUser actor,
                                    @RequestParam(required = false) ObjectId userId,
                                    @PageableDefault(size = 50) Pageable pageable) {
        return auditService.list(actor, userId, pageable);
    }
}