package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.reference.*;
import com.example.pay_scope.entities.reference.ReferenceItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.example.pay_scope.service.dto.Views.*;

import java.util.List;

/** Нормативно-справочные данные для списков выбора на формах (раздел 3.1: выбор из справочников). */
@Service
@RequiredArgsConstructor
public class ReferenceService {

    private final RefRoleRepository roles;
    private final RefPaymentMethodRepository paymentMethods;
    private final RefInvoiceStatusRepository invoiceStatuses;
    private final RefBankResultRepository bankResults;
    private final RefJournalReasonRepository journalReasons;
    private final RefRatingCategoryRepository ratingCategories;

    public List<ReferenceView> roles() { return map(roles.findAll()); }
    public List<ReferenceView> paymentMethods() { return map(paymentMethods.findAll()); }
    public List<ReferenceView> invoiceStatuses() { return map(invoiceStatuses.findAll()); }
    public List<ReferenceView> bankResults() { return map(bankResults.findAll()); }
    public List<ReferenceView> journalReasons() { return map(journalReasons.findAll()); }

    public List<RatingCategoryView> ratingCategories() {
        return ratingCategories.findAll().stream()
                .map(c -> new RatingCategoryView(c.getCode(), c.getName(), c.getMinScore(), c.getMaxScore()))
                .toList();
    }

    private List<ReferenceView> map(List<? extends ReferenceItem> items) {
        return items.stream().map(i -> new ReferenceView(i.getCode(), i.getName())).toList();
    }
}

