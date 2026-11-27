package com.example.pay_scope.Repositories.User;

import com.example.pay_scope.entities.User;
import org.bson.types.ObjectId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, ObjectId>, UserRepositoryCustom {
    Optional<User> findByLogin(String login);
    boolean existsByLogin(String login);
}
