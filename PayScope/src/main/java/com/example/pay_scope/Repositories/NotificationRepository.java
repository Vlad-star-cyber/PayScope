package com.example.pay_scope.Repositories;

import com.example.pay_scope.entities.Notification;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface NotificationRepository extends MongoRepository<Notification, ObjectId> {
    @Query(value = "{ 'clientId': ?0, 'isRead': false }", count = true)
    long countUnread(ObjectId clientId);
    boolean markAsRead(ObjectId notificationId, ObjectId clientId, Instant readAt);
    Page<Notification> findByClientIdOrderByCreatedAtDesc(ObjectId clientId, Pageable pageable);
    @Query(value = "{ 'clientId': ?0, 'isRead': false }", count = true)
    long countUnread(ObjectId clientId);
}
}
