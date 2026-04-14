package com.smartserve.restaurant.order;

import com.smartserve.restaurant.entity.Order;
import com.smartserve.restaurant.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByRestaurantId(Long restaurantId);
    
    List<Order> findByRestaurantIdAndOrderStatus(Long restaurantId, OrderStatus orderStatus);
    
    /**
     * Find order by ID with tenant isolation.
     * Always use this instead of findById for tenant-safe queries.
     */
    Optional<Order> findByIdAndRestaurantId(Long id, Long restaurantId);
}
