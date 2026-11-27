package com.example.pay_scope.Repositories.Payment;

import com.example.pay_scope.Repositories.filter.PaymentFilter;
import com.example.pay_scope.entities.Payment;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface PaymentRepositoryCustom {
    Page<Payment> search(PaymentFilter filter, Pageable pageable);
    BigDecimal sumAmountByInvoiceId(ObjectId invoiceId);
}
