package com.smartserve.restaurant.staff.service;

import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import com.smartserve.restaurant.staff.capability.entity.CapabilityEntity;
import com.smartserve.restaurant.staff.capability.entity.RoleCapability;
import com.smartserve.restaurant.staff.capability.repository.CapabilityRepository;
import com.smartserve.restaurant.staff.capability.repository.RoleCapabilityRepository;
import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import com.smartserve.restaurant.staff.domain.repository.RoleEntityRepository;
import com.smartserve.restaurant.staff.dto.RoleDTO;
import com.smartserve.restaurant.staff.exception.DuplicateRoleException;
import com.smartserve.restaurant.staff.exception.IllegalOperationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoleService {

    private final RoleEntityRepository roleEntityRepository;
    private final RoleCapabilityRepository roleCapabilityRepository;
    private final CapabilityRepository capabilityRepository;
    private final RestaurantRepository restaurantRepository;
    private final CapabilityChecker capabilityChecker;

    public List<RoleDTO> getRolesForRestaurant(Long restaurantId) {
        return roleEntityRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public RoleDTO createRole(String name, Long restaurantId) {
        if (roleEntityRepository.existsByNameAndRestaurantId(name, restaurantId)) {
            throw new DuplicateRoleException("Role '" + name + "' already exists for this restaurant");
        }

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        RoleEntity role = RoleEntity.builder()
                .name(name)
                .restaurant(restaurant)
                .systemRole(false)
                .build();
        role = roleEntityRepository.save(role);

        log.info("Custom role created: name={}, restaurantId={}", name, restaurantId);
        return toDTO(role);
    }

    @Transactional
    public void deleteRole(Long roleId, Long restaurantId) {
        RoleEntity role = roleEntityRepository.findById(roleId)
                .filter(r -> r.getRestaurant().getId().equals(restaurantId))
                .orElseThrow(() -> new ResourceNotFoundException("Role not found in your restaurant"));

        if (role.isSystemRole()) {
            throw new IllegalOperationException("Cannot delete a system role: " + role.getName());
        }

        roleCapabilityRepository.deleteByRoleId(roleId);
        roleEntityRepository.delete(role);
        log.info("Role deleted: roleId={}, restaurantId={}", roleId, restaurantId);
    }

    @Transactional
    public void updateRoleCapabilities(Long roleId, Set<Long> capabilityIds, Long restaurantId) {
        RoleEntity role = roleEntityRepository.findById(roleId)
                .filter(r -> r.getRestaurant().getId().equals(restaurantId))
                .orElseThrow(() -> new ResourceNotFoundException("Role not found in your restaurant"));

        // Delete existing mappings
        roleCapabilityRepository.deleteByRoleId(roleId);

        // Create new mappings
        for (Long capabilityId : capabilityIds) {
            CapabilityEntity capability = capabilityRepository.findById(capabilityId)
                    .orElseThrow(() -> new ResourceNotFoundException("Capability not found: " + capabilityId));

            RoleCapability mapping = RoleCapability.builder()
                    .role(role)
                    .capability(capability)
                    .build();
            roleCapabilityRepository.save(mapping);
        }

        // Evict cache so updated capabilities take effect immediately
        capabilityChecker.evictRoleCache(roleId);
        log.info("Role capabilities updated: roleId={}, capabilityCount={}", roleId, capabilityIds.size());
    }

    private RoleDTO toDTO(RoleEntity role) {
        Set<Long> capabilityIds = roleCapabilityRepository.findByRoleId(role.getId())
                .stream()
                .map(rc -> rc.getCapability().getId())
                .collect(Collectors.toSet());

        return RoleDTO.builder()
                .id(role.getId())
                .name(role.getName())
                .systemRole(role.isSystemRole())
                .capabilityIds(capabilityIds)
                .build();
    }
}
