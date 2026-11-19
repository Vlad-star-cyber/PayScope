package com.example.pay_scope.Repositories;

import com.example.pay_scope.entities.AuditLogEntry;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLogEntry, ObjectId> {
    Page<AuditLogEntry> findAllByOrderByTimestampDesc(Pageable pageable);
    Page<AuditLogEntry> findByUserIdOrderByTimestampDesc(ObjectId userId, Pageable pageable);
}
