package com.example.pay_scope.Repositories.ClientRating;

import com.example.pay_scope.entities.ClientRating;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ClientRatingRepository extends MongoRepository<ClientRating, ObjectId>,
        ClientRatingRepositoryCustom {

    Optional<ClientRating> findFirstByClientIdOrderByCalculatedAtDesc(ObjectId clientId);
    List<ClientRating> findByClientIdOrderByCalculatedAtAsc(ObjectId clientId);
}
