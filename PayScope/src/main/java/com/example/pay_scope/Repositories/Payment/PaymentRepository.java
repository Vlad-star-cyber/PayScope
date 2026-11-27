package com.example.pay_scope.Repositories.Payment;

import com.example.pay_scope.Repositories.filter.PaymentFilter;
import com.example.pay_scope.entities.Payment;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends MongoRepository<Payment, ObjectId> {
    List<Payment> findByInvoiceIdOrderByPaymentDateAsc(ObjectId invoiceId);
    Optional<Payment> findByIdAndClientId(ObjectId id, ObjectId clientId);
    boolean existsByBankOperationNumber(String bankOperationNumber);
    boolean existsByClientIdAndInvoiceIdAndAmountAndPaymentDate(
            ObjectId clientId, ObjectId invoiceId, BigDecimal amount, LocalDate paymentDate);
    Page<Payment> search(PaymentFilter f, Pageable pageable);
}
