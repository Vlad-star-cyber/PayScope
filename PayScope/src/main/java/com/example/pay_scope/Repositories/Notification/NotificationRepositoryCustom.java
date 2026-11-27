package com.example.pay_scope.Repositories.Notification;

import org.bson.types.ObjectId;

import java.time.Instant;

public interface NotificationRepositoryCustom {
    boolean markAsRead(ObjectId notificationId, ObjectId clientId, Instant readAt);
}
