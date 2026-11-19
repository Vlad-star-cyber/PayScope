package com.example.pay_scope.Repositories;

import com.example.pay_scope.entities.Contract;
import com.example.pay_scope.entities.enums.PaymentMethod;
import org.bson.types.ObjectId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public interface ContractRepository extends JpaRepository<Contract, Integer> {
    Contract findByClientId(int clientId);
    Contract findByNumber(String number);
    List<Contract> findByClientIdOrderByDateDesc(ObjectId clientId);
    Optional<Contract> findByIdAndClientId(ObjectId id, ObjectId clientId);
    boolean existsByNumber(String number);
    boolean existsByClientId(ObjectId clientId);
    Map<PaymentMethod, Long> countClientsByPaymentMethod();
}
