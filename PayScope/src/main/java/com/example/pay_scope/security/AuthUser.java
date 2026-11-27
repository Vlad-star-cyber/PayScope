package com.example.pay_scope.security;

import com.example.pay_scope.entities.enums.Role;
import org.bson.types.ObjectId;

public record AuthUser(ObjectId id, String login, Role role, ObjectId clientId) {
    public boolean isAdmin() { return role == Role.ADMIN; }
}
