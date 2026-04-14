package com.smartserve.restaurant.repository;

import com.smartserve.restaurant.entity.CustomerSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerSessionRepository extends JpaRepository<CustomerSession, Long> {

    Optional<CustomerSession> findBySessionToken(String sessionToken);
}
