package com.example.pay_scope.Repositories.Contract;

import com.example.pay_scope.Repositories.MongoValues;
import com.example.pay_scope.entities.Contract;
import com.example.pay_scope.entities.enums.PaymentMethod;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.bson.Document;

import java.util.EnumMap;
import java.util.Map;

public class ContractRepositoryCustomImpl implements ContractRepositoryCustom{
    private final MongoTemplate template;

    public ContractRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public Map<PaymentMethod, Long> countClientsByPaymentMethod() {
        Aggregation agg = Aggregation.newAggregation(Contract.class,
                Aggregation.group("paymentMethod", "clientId"),
                Aggregation.group("paymentMethod").count().as("clientsCount"));

        Map<PaymentMethod, Long> result = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod m : PaymentMethod.values()) result.put(m, 0L);

        for (Document d : template.aggregate(agg, Contract.class, Document.class).getMappedResults()) {
            result.put(PaymentMethod.valueOf(d.getString("_id")), MongoValues.longValue(d.get("clientsCount")));
        }
        return result;
    }
}
