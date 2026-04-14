package com.smartserve.restaurant.staff.capability.repository;

import com.smartserve.restaurant.staff.capability.entity.CapabilityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CapabilityRepository extends JpaRepository<CapabilityEntity, Long> {

    Optional<CapabilityEntity> findByName(String name);

    boolean existsByName(String name);
}
