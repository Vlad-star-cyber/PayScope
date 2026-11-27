package com.example.pay_scope.Repositories.User;

import com.example.pay_scope.entities.User;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;

public class UserRepositoryCustomImpl implements UserRepositoryCustom {
    private final MongoTemplate template;

    public UserRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public int incrementFailedAttempts(ObjectId userId) {
        User updated = template.findAndModify(byId(userId), new Update().inc("failedAttempts", 1),
                FindAndModifyOptions.options().returnNew(true), User.class);
        return updated == null ? 0 : updated.getFailedAttempts();
    }

    @Override
    public void lockUntil(ObjectId userId, Instant until) {
        template.updateFirst(byId(userId),
                new Update().set("lockedUntil", until).set("failedAttempts", 0), User.class);
    }

    @Override
    public void registerSuccessfulLogin(ObjectId userId, Instant now) {
        template.updateFirst(byId(userId),
                new Update().set("failedAttempts", 0).set("lockedUntil", null).set("lastLoginAt", now), User.class);
    }

    @Override
    public void setBlocked(ObjectId userId, boolean blocked) {
        template.updateFirst(byId(userId), new Update().set("isBlocked", blocked), User.class);
    }

    @Override
    public void updatePasswordHash(ObjectId userId, String passwordHash) {
        template.updateFirst(byId(userId), new Update().set("passwordHash", passwordHash), User.class);
    }

    private Query byId(ObjectId id) {
        return Query.query(Criteria.where("_id").is(id));
    }
}
