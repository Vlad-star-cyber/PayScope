package com.example.pay_scope.Repositories.Payment;

import com.example.pay_scope.Repositories.MongoValues;
import com.example.pay_scope.Repositories.filter.PaymentFilter;
import com.example.pay_scope.entities.Payment;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.bson.Document;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class PaymentRepositoryCustomImpl implements PaymentRepositoryCustom {
    private final MongoTemplate template;

    public PaymentRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public Page<Payment> search(PaymentFilter f, Pageable pageable) {
        List<Criteria> parts = new ArrayList<>();
        if (f.clientId() != null) parts.add(Criteria.where("clientId").is(f.clientId()));
        if (f.invoiceId() != null) parts.add(Criteria.where("invoiceId").is(f.invoiceId()));
        if (f.from() != null) parts.add(Criteria.where("paymentDate").gte(f.from()));
        if (f.to() != null) parts.add(Criteria.where("paymentDate").lte(f.to()));
        Query query = parts.isEmpty() ? new Query() : new Query(new Criteria().andOperator(parts));

        long total = template.count(query, Payment.class);
        Sort sort = pageable.getSort().isSorted() ? pageable.getSort() : Sort.by(Sort.Direction.DESC, "paymentDate");
        List<Payment> content = template.find(query.with(pageable).with(sort), Payment.class);
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public BigDecimal sumAmountByInvoiceId(ObjectId invoiceId) {
        Aggregation agg = Aggregation.newAggregation(Payment.class,
                Aggregation.match(Criteria.where("invoiceId").is(invoiceId)),
                Aggregation.group().sum("amount").as("total"));
        Document d = template.aggregate(agg, Payment.class, Document.class).getUniqueMappedResult();
        return d == null ? BigDecimal.ZERO : MongoValues.decimal(d.get("total"));
    }
}
