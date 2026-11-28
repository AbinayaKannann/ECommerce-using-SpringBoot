package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {
    Optional<UserProfile> findByUser(Account user);
    Optional<UserProfile> findByUserId(Long userId);
}
