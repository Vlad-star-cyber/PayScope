package com.example.pay_scope.Repositories;

import com.example.pay_scope.entities.Deal;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

public interface DealRepository extends MongoRepository<Deal, ObjectId> {
    List<Deal> findByContractIdOrderByDateDesc(ObjectId contractId);
    List<Deal> findByContractIdIn(Collection<ObjectId> contractIds);
    boolean existsByContractId(ObjectId contractId);
}
