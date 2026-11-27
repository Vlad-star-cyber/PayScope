package com.example.pay_scope.Repositories.Contract;

import com.example.pay_scope.entities.enums.PaymentMethod;
import java.util.Map;

public interface ContractRepositoryCustom {
    Map<PaymentMethod, Long> countClientsByPaymentMethod();
}
