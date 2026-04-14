package com.smartserve.restaurant.staff.capability.repository;

import com.smartserve.restaurant.staff.capability.entity.RoleCapability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoleCapabilityRepository extends JpaRepository<RoleCapability, Long> {

    List<RoleCapability> findByRoleId(Long roleId);

    void deleteByRoleId(Long roleId);
}
