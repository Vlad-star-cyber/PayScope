package com.example.pay_scope.Repositories.reference;

import com.example.pay_scope.entities.reference.ReferenceItem;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.repository.NoRepositoryBean;
import java.util.Optional;

@NoRepositoryBean
public interface ReferenceRepository<T extends ReferenceItem> extends MongoRepository<T, ObjectId> {
    Optional<T> findByCode(String code);
}
