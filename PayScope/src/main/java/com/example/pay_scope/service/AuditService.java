package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.AuditLogRepository;
import com.example.pay_scope.entities.AuditLogEntry;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;
    private final Clock clock;

    public void log(AuthUser actor, AuditAction action, String entity, ObjectId entityId, String details) {
        log(actor == null ? null : actor.id(), actor == null ? null : actor.login(),
                action, entity, entityId, details);
    }

    public void log(ObjectId userId, String login, AuditAction action, String entity,
                    ObjectId entityId, String details) {
        repository.save(new AuditLogEntry(null, clock.instant(), userId, cut(login, 50),
                action, cut(entity, 50), entityId, cut(details, 1000)));
    }

    public Page<AuditLogEntry> list(AuthUser actor, ObjectId userId, Pageable pageable) {
        Access.requireAdmin(actor);
        return userId == null
                ? repository.findAllByOrderByTimestampDesc(pageable)
                : repository.findByUserIdOrderByTimestampDesc(userId, pageable);
    }

    private static String cut(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
