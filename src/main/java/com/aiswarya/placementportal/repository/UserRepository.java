
package com.aiswarya.placementportal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.aiswarya.placementportal.entity.User;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);
}
