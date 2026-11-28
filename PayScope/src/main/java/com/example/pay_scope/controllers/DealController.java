package com.example.pay_scope.controllers;

import com.example.pay_scope.entities.Deal;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.DealService;
import com.example.pay_scope.service.dto.Commands.DealData;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** UC-05 «Регистрировать сделки» (FR-09). */
@RestController
@RequestMapping("/api/deals")
@RequiredArgsConstructor
public class DealController {

    private final DealService dealService;

    @GetMapping
    public List<Deal> listByContract(@AuthenticationPrincipal AuthUser actor,
                                     @RequestParam ObjectId contractId) {
        return dealService.listByContract(actor, contractId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Deal create(@AuthenticationPrincipal AuthUser actor, @RequestBody DealData data) {
        return dealService.create(actor, data);
    }

    @PutMapping("/{id}")
    public Deal update(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id,
                       @RequestBody DealData data) {
        return dealService.update(actor, id, data);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        dealService.delete(actor, id);
    }
}