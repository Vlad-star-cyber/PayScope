package com.example.pay_scope.Repositories.BankOperationJournal;

import com.example.pay_scope.Repositories.filter.JournalFilter;
import com.example.pay_scope.entities.BankOperationJournalEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BankOperationJournalRepositoryCustom {
    Page<BankOperationJournalEntry> search(JournalFilter filter, Pageable pageable);
}
