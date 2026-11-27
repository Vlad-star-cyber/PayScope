package com.example.pay_scope.Repositories.Invoice;

import com.example.pay_scope.Repositories.MongoValues;
import com.example.pay_scope.Repositories.filter.InvoiceFilter;
import com.example.pay_scope.Repositories.projection.ClientDebt;
import com.example.pay_scope.Repositories.projection.ClientDelayStat;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.TypedAggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import com.example.pay_scope.entities.Client;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InvoiceRepositoryCustomImpl implements InvoiceRepositoryCustom {

    private final MongoTemplate template;

    public InvoiceRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public Page<Invoice> search(InvoiceFilter filter, Pageable pageable) {
        Query query = toQuery(filter);
        long total = template.count(query, Invoice.class);
        Sort sort = pageable.getSort().isSorted() ? pageable.getSort() : Sort.by("dueDate");
        List<Invoice> content = template.find(query.with(pageable).with(sort), Invoice.class);
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public BigDecimal sumBalance(InvoiceFilter filter) {
        Aggregation agg = Aggregation.newAggregation(Invoice.class,
                Aggregation.match(toCriteria(filter)),
                Aggregation.group().sum("balance").as("total"));
        Document d = template.aggregate(agg, Invoice.class, Document.class).getUniqueMappedResult();
        return d == null ? BigDecimal.ZERO : MongoValues.decimal(d.get("total"));
    }

    @Override
    public List<Invoice> findOverdue(LocalDate today, int limit) {
        Query q = overdueQuery(today).with(Sort.by("dueDate")).limit(limit);
        return template.find(q, Invoice.class);
    }

    @Override
    public long countOverdue(LocalDate today) {
        return template.count(overdueQuery(today), Invoice.class);
    }

    @Override
    public long markOverdue(LocalDate today) {
        Query q = Query.query(Criteria.where("status").in(InvoiceStatus.UNPAID, InvoiceStatus.PARTIALLY_PAID)
                .and("dueDate").lt(today)
                .and("balance").gt(BigDecimal.ZERO));
        return template.updateMulti(q, new Update().set("status", InvoiceStatus.OVERDUE), Invoice.class)
                .getModifiedCount();
    }

    @Override
    public List<ClientDebt> debtByClient() {
        TypedAggregation<Invoice> agg = Aggregation.newAggregation(Invoice.class,
                Aggregation.match(Criteria.where("balance").gt(BigDecimal.ZERO)),
                Aggregation.group("clientId").sum("balance").as("totalDebt").count().as("unpaidInvoices"),
                Aggregation.sort(Sort.Direction.DESC, "totalDebt"));

        List<ClientDebt> result = new ArrayList<>();
        for (Document d : template.aggregate(agg, Document.class).getMappedResults()) {
            result.add(new ClientDebt(
                    d.getObjectId("_id"),
                    MongoValues.decimal(d.get("totalDebt")),
                    MongoValues.longValue(d.get("unpaidInvoices"))));
        }
        return result;
    }

    @Override
    public List<ClientDelayStat> topClientsByAverageDelay(int limit) {
        TypedAggregation<Invoice> agg = Aggregation.newAggregation(Invoice.class,
                Aggregation.match(Criteria.where("status").is(InvoiceStatus.PAID).and("delayDays").ne(null)),
                Aggregation.group("clientId").avg("delayDays").as("avgDelayDays").count().as("paidInvoices"),
                Aggregation.sort(Sort.Direction.DESC, "avgDelayDays"),
                Aggregation.limit(limit));

        List<Document> rows = template.aggregate(agg, Document.class).getMappedResults();
        if (rows.isEmpty()) return List.of();

        List<ObjectId> ids = rows.stream().map(d -> d.getObjectId("_id")).toList();
        Map<ObjectId, String> names = new HashMap<>();
        template.find(Query.query(Criteria.where("_id").in(ids)), Client.class)
                .forEach(c -> names.put(c.getId(), c.getName()));

        List<ClientDelayStat> result = new ArrayList<>();
        for (Document d : rows) {
            ObjectId id = d.getObjectId("_id");
            result.add(new ClientDelayStat(id, names.getOrDefault(id, ""),
                    ((Number) d.get("avgDelayDays")).doubleValue(),
                    MongoValues.longValue(d.get("paidInvoices"))));
        }
        return result;
    }

    /* ---------- вспомогательные методы ---------- */

    private Query overdueQuery(LocalDate today) {
        return Query.query(Criteria.where("balance").gt(BigDecimal.ZERO).and("dueDate").lt(today));
    }

    private Query toQuery(InvoiceFilter f) {
        return new Query(toCriteria(f));
    }

    private Criteria toCriteria(InvoiceFilter f) {
        List<Criteria> parts = new ArrayList<>();
        if (f.clientId() != null) parts.add(Criteria.where("clientId").is(f.clientId()));
        if (f.status() != null) parts.add(Criteria.where("status").is(f.status()));
        if (f.dueFrom() != null) parts.add(Criteria.where("dueDate").gte(f.dueFrom()));
        if (f.dueTo() != null) parts.add(Criteria.where("dueDate").lte(f.dueTo()));
        return parts.isEmpty() ? new Criteria() : new Criteria().andOperator(parts);
    }
}
