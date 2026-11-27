package com.example.pay_scope.Repositories.BankOperationJournal;

import com.example.pay_scope.Repositories.filter.JournalFilter;
import com.example.pay_scope.entities.BankOperationJournalEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.List;

public class BankOperationJournalRepositoryCustomImpl implements BankOperationJournalRepositoryCustom {

    private final MongoTemplate template;

    public BankOperationJournalRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public Page<BankOperationJournalEntry> search(JournalFilter f, Pageable pageable) {
        List<Criteria> parts = new ArrayList<>();
        if (f.from() != null) parts.add(Criteria.where("createdAt").gte(f.from()));
        if (f.to() != null) parts.add(Criteria.where("createdAt").lt(f.to()));
        if (f.clientId() != null) parts.add(Criteria.where("clientId").is(f.clientId()));
        if (f.reason() != null) parts.add(Criteria.where("reason").is(f.reason()));
        if (f.bankResult() != null) parts.add(Criteria.where("bankResult").is(f.bankResult()));
        Query query = parts.isEmpty() ? new Query() : new Query(new Criteria().andOperator(parts));

        long total = template.count(query, BankOperationJournalEntry.class);
        Sort sort = pageable.getSort().isSorted() ? pageable.getSort() : Sort.by(Sort.Direction.DESC, "createdAt");
        List<BankOperationJournalEntry> content =
                template.find(query.with(pageable).with(sort), BankOperationJournalEntry.class);
        return new PageImpl<>(content, pageable, total);
    }
}
