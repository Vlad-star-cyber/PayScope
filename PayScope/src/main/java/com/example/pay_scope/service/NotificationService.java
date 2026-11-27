package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Notification.NotificationRepository;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.Notification;
import com.example.pay_scope.entities.Payment;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import com.example.pay_scope.service.dto.Views.*;

import java.time.Clock;

/** UC-18 «Просматривать уведомления о платежах» (FR-27, FR-37). Уведомление хранится в базе данных. */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    /** Вызывается из транзакции регистрации платежа (FR-27). */
    public Notification createForPayment(Payment payment, Invoice invoice) {
        return notificationRepository.save(new Notification(null, invoice.getClientId(), payment.id(),
                invoice.getId(), payment.amount(), invoice.getStatus(), invoice.getBalance(),
                false, clock.instant(), null));
    }

    public Page<NotificationView> list(AuthUser actor, Pageable pageable) {
        ObjectId clientId = Access.requireClient(actor);
        return notificationRepository.findByClientIdOrderByCreatedAtDesc(clientId, pageable).map(n ->
                new NotificationView(n.getId(), n.getInvoiceId(), n.getPaymentId(), n.getPaymentAmount(),
                        n.getInvoiceStatus(), n.getInvoiceStatus().getField(), n.getBalance(),
                        n.isRead(), n.getCreatedAt(), n.getReadAt()));
    }

    public long unreadCount(AuthUser actor) {
        return notificationRepository.countUnread(Access.requireClient(actor));
    }

    /** Единственное изменяющее действие клиента (FR-38); отбор по владельцу выполняется в запросе. */
    public void markAsRead(AuthUser actor, ObjectId notificationId) {
        ObjectId clientId = Access.requireClient(actor);
        if (!notificationRepository.markAsRead(notificationId, clientId, clock.instant())) {
            throw BusinessException.notFound("Уведомление не найдено или уже отмечено прочитанным.");
        }
    }
}
