package com.smartserve.restaurant.repository;

import com.smartserve.restaurant.entity.Dish;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DishRepository extends JpaRepository<Dish, Long> {

    List<Dish> findByMenuRestaurantId(Long restaurantId);
    
    /**
     * Find dish by ID with tenant isolation.
     * Always use this instead of findById for tenant-safe queries.
     */
    Optional<Dish> findByIdAndMenuRestaurantId(Long id, Long restaurantId);
}
