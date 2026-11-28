package com.example.pay_scope.controllers;

import com.example.pay_scope.entities.Contract;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.ContractService;
import com.example.pay_scope.service.dto.Commands.ContractData;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** UC-04 «Управлять договорами», UC-15 (FR-08, FR-35). */
@RestController
@RequestMapping("/api/contracts")
@RequiredArgsConstructor
public class ContractController {

    private final ContractService contractService;

    /** Для роли «Клиент» параметр clientId игнорируется: возвращаются договоры его клиента. */
    @GetMapping
    public List<Contract> listByClient(@AuthenticationPrincipal AuthUser actor,
                                       @RequestParam(required = false) ObjectId clientId) {
        return contractService.listByClient(actor, clientId);
    }

    @GetMapping("/{id}")
    public Contract get(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        return contractService.get(actor, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Contract create(@AuthenticationPrincipal AuthUser actor, @RequestBody ContractData data) {
        return contractService.create(actor, data);
    }

    @PutMapping("/{id}")
    public Contract update(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id,
                           @RequestBody ContractData data) {
        return contractService.update(actor, id, data);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        contractService.delete(actor, id);
    }
}