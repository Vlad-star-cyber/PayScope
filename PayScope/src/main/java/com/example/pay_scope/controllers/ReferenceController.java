package com.example.pay_scope.controllers;

import com.example.pay_scope.service.ReferenceService;
import com.example.pay_scope.service.dto.Views.RatingCategoryView;
import com.example.pay_scope.service.dto.Views.ReferenceView;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Нормативно-справочные данные для списков выбора на формах. */
@RestController
@RequestMapping("/api/reference")
@RequiredArgsConstructor
public class ReferenceController {

    private final ReferenceService referenceService;

    @GetMapping("/roles")
    public List<ReferenceView> roles() { return referenceService.roles(); }

    @GetMapping("/payment-methods")
    public List<ReferenceView> paymentMethods() { return referenceService.paymentMethods(); }

    @GetMapping("/invoice-statuses")
    public List<ReferenceView> invoiceStatuses() { return referenceService.invoiceStatuses(); }

    @GetMapping("/bank-results")
    public List<ReferenceView> bankResults() { return referenceService.bankResults(); }

    @GetMapping("/journal-reasons")
    public List<ReferenceView> journalReasons() { return referenceService.journalReasons(); }

    @GetMapping("/rating-categories")
    public List<RatingCategoryView> ratingCategories() { return referenceService.ratingCategories(); }
}