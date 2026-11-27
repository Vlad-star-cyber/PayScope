package com.example.pay_scope.Repositories.Client;

import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.enums.PaymentMethod;

import java.util.List;

public interface ClientRepositoryCustom {
    List<Client> findByPaymentMethod(PaymentMethod method);
}
