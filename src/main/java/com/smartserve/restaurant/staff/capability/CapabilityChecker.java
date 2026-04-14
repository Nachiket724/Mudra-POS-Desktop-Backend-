package com.smartserve.restaurant.staff.capability;

import com.smartserve.restaurant.entity.User;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.entity.RoleCapability;
import com.smartserve.restaurant.staff.capability.repository.RoleCapabilityRepository;
import com.smartserve.restaurant.staff.exception.InsufficientCapabilityException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service-layer capability validation.
 * Resolves capabilities from the database with Spring Cache.
 *
 * - OWNER role bypasses all capability checks (short-circuit before cache/DB)
 * - Other roles are checked against role-capability mappings in the database
 * - Capabilities are cached per roleId to avoid repeated DB queries
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class CapabilityChecker {

    private static final String OWNER_ROLE = "OWNER";

    private final RoleCapabilityRepository roleCapabilityRepository;

    /**
     * Checks if current user has the required capability. Throws if not.
     * OWNER always passes. Other roles checked against DB-driven capabilities.
     */
    public void requireCapability(String capabilityName) {
        User user = SecurityUtil.getCurrentUser();

        if (isOwner(user)) {
            log.debug("Capability check bypassed for OWNER: {}", capabilityName);
            return;
        }

        if (!hasCapability(user, capabilityName)) {
            log.warn("Capability denied: userId={}, capability={}", user.getId(), capabilityName);
            throw new InsufficientCapabilityException(
                    "You do not have permission to perform this action: " + capabilityName);
        }

        log.debug("Capability granted: userId={}, capability={}", user.getId(), capabilityName);
    }

    /**
     * Checks if user has capability without throwing exception.
     * OWNER bypasses all checks. Other roles resolved from cached DB lookups.
     */
    public boolean hasCapability(User user, String capabilityName) {
        if (isOwner(user)) {
            return true;
        }

        if (user.getRoleEntity() == null || user.getRoleEntity().getId() == null) {
            return false;
        }

        Set<String> capabilities = getCapabilitiesForRole(user.getRoleEntity().getId());
        return capabilities.contains(capabilityName);
    }

    /**
     * Loads capabilities for a role from the database, cached by roleId.
     */
    @Cacheable("roleCapabilities")
    public Set<String> getCapabilitiesForRole(Long roleId) {
        log.debug("Loading capabilities from DB for roleId={}", roleId);
        List<RoleCapability> mappings = roleCapabilityRepository.findByRoleId(roleId);
        return mappings.stream()
                .map(rc -> rc.getCapability().getName())
                .collect(Collectors.toSet());
    }

    /**
     * Evicts the cached capabilities for a specific role.
     * Call this when a role's capabilities are modified.
     */
    @CacheEvict(value = "roleCapabilities", key = "#roleId")
    public void evictRoleCache(Long roleId) {
        log.debug("Evicting capability cache for roleId={}", roleId);
    }

    private boolean isOwner(User user) {
        return user.getRoleEntity() != null
                && OWNER_ROLE.equals(user.getRoleEntity().getName());
    }
}
