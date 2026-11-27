package com.example.pay_scope.Repositories.Notification;

import com.example.pay_scope.entities.Notification;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;


public class NotificationRepositoryCustomImpl implements NotificationRepositoryCustom {

    private final MongoTemplate template;

    public NotificationRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public boolean markAsRead(ObjectId notificationId, ObjectId clientId, Instant readAt) {
        Query q = Query.query(Criteria.where("_id").is(notificationId)
                .and("clientId").is(clientId)
                .and("isRead").is(false));
        Update u = new Update().set("isRead", true).set("readAt", readAt);
        return template.updateFirst(q, u, Notification.class).getModifiedCount() > 0;
    }
}

