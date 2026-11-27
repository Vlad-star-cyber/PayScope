package com.example.pay_scope.Repositories.Client;

import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.Contract;
import com.example.pay_scope.entities.enums.PaymentMethod;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

public class ClientRepositoryCustomImpl implements ClientRepositoryCustom{
    private final MongoTemplate template;

    public ClientRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public List<Client> findByPaymentMethod(PaymentMethod method) {
        List<ObjectId> clientIds = template.findDistinct(
                Query.query(Criteria.where("paymentMethod").is(method)),
                "clientId", Contract.class, ObjectId.class);
        if (clientIds.isEmpty()) return List.of();
        return template.find(
                Query.query(Criteria.where("_id").in(clientIds)).with(Sort.by("name")), Client.class);
    }

}
