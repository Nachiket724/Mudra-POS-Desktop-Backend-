package com.smartserve.restaurant.repository;

import com.smartserve.restaurant.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // Tenant-scoped queries with soft-delete filtering
    List<User> findByRestaurantIdAndDeletedFalse(Long restaurantId);

    Optional<User> findByIdAndRestaurantIdAndDeletedFalse(Long id, Long restaurantId);

    List<User> findByRestaurantIdAndRoleEntityNameAndDeletedFalse(Long restaurantId, String roleName);

    // Keep original for cases that need to include deleted users
    Optional<User> findByIdAndRestaurantId(Long id, Long restaurantId);
}
