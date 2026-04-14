package com.smartserve.restaurant.staff.domain.repository;

import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleEntityRepository extends JpaRepository<RoleEntity, Long> {

    List<RoleEntity> findByRestaurantId(Long restaurantId);

    Optional<RoleEntity> findByNameAndRestaurantId(String name, Long restaurantId);

    boolean existsByNameAndRestaurantId(String name, Long restaurantId);
}
