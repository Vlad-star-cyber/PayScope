package com.example.pay_scope.Repositories.Invoice;

import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends MongoRepository<Invoice, ObjectId>, InvoiceRepositoryCustom {
    Optional<Invoice> findByIdAndClientId(ObjectId id, ObjectId clientId);
    List<Invoice> findByDealId(ObjectId dealId);
    List<Invoice> findByDealIdIn(Collection<ObjectId> dealIds);
    List<Invoice> findByClientIdAndStatus(ObjectId clientId, InvoiceStatus status);
    boolean existsByDealId(ObjectId dealId);
}
