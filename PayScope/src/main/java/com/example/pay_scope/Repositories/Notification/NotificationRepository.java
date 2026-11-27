package com.example.pay_scope.Repositories.Notification;

import com.example.pay_scope.entities.Notification;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends MongoRepository<Notification, ObjectId>, NotificationRepositoryCustom {

    Page<Notification> findByClientIdOrderByCreatedAtDesc(ObjectId clientId, Pageable pageable);
    @Query(value = "{ 'clientId': ?0, 'isRead': false }", count = true)
    long countUnread(ObjectId clientId);
}
