package com.smartserve.restaurant.customer.repository;

import com.smartserve.restaurant.customer.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    List<Customer> findByRestaurantId(Long restaurantId);

    Optional<Customer> findByIdAndRestaurantId(Long id, Long restaurantId);
}
