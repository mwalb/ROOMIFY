package com.ROOMIFY.Roomify.repository;

import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmail(String email);
    List<User> findByVerificationStatus(VerificationStatus verificationStatus);

}
