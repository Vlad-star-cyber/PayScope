package com.example.pay_scope.Repositories.User;

import org.bson.types.ObjectId;

import java.time.Instant;

public interface UserRepositoryCustom {
    int incrementFailedAttempts(ObjectId userId);
    void lockUntil(ObjectId userId, Instant until);
    void registerSuccessfulLogin(ObjectId userId, Instant now);
    void setBlocked(ObjectId userId, boolean blocked);
    void updatePasswordHash(ObjectId userId, String passwordHash);
}
