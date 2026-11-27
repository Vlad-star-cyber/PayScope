package com.example.pay_scope.Repositories.Contract;

import com.example.pay_scope.entities.Contract;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContractRepository extends MongoRepository<Contract, ObjectId>, ContractRepositoryCustom {
    List<Contract> findByClientIdOrderByDateDesc(ObjectId clientId);
    Optional<Contract> findByIdAndClientId(ObjectId id, ObjectId clientId);
    boolean existsByNumber(String number);
    boolean existsByClientId(ObjectId clientId);
}
