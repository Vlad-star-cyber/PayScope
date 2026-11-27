package com.example.pay_scope.service;

import com.example.pay_scope.entities.enums.Role;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import org.bson.types.ObjectId;

public final class Access {
    private Access() {}

    public static void requireAdmin(AuthUser actor) {
        if (actor == null || actor.role() != Role.ADMIN) {
            throw BusinessException.forbidden("Действие доступно только администратору системы.");
        }
    }

    /** Для роли «Клиент» возвращает идентификатор его клиента, для администратора – null (без ограничения). */
    public static ObjectId clientScope(AuthUser actor) {
        if (actor == null) throw BusinessException.unauthorized("Требуется вход в систему.");
        if (actor.role() == Role.CLIENT) {
            if (actor.clientId() == null) {
                throw BusinessException.forbidden("Учётная запись не связана с клиентом. Обратитесь к администратору.");
            }
            return actor.clientId();
        }
        return null;
    }

    public static ObjectId requireClient(AuthUser actor) {
        if (actor == null || actor.role() != Role.CLIENT) {
            throw BusinessException.forbidden("Раздел доступен только клиенту.");
        }
        return clientScope(actor);
    }
}
