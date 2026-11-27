package com.example.pay_scope.Repositories.Client;

import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.enums.PaymentMethod;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends MongoRepository<Client, ObjectId> {
    Optional<Client> findByUnp(String unp);
    boolean existsByUnp(String unp);
    Page<Client> findByNameContainingIgnoreCaseOrUnpContaining(String name, String unp, Pageable pageable);
    List<Client> findByPaymentMethod(PaymentMethod method);
}
