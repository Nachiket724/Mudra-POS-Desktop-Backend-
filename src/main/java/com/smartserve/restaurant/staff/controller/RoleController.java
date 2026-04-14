package com.smartserve.restaurant.staff.controller;

import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import com.smartserve.restaurant.staff.dto.CreateRoleRequestDTO;
import com.smartserve.restaurant.staff.dto.RoleDTO;
import com.smartserve.restaurant.staff.dto.UpdateRoleCapabilitiesRequestDTO;
import com.smartserve.restaurant.staff.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/staff/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;
    private final CapabilityChecker capabilityChecker;

    @GetMapping
    public ResponseEntity<List<RoleDTO>> listRoles() {
        capabilityChecker.requireCapability("STAFF_CREATE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return ResponseEntity.ok(roleService.getRolesForRestaurant(restaurantId));
    }

    @PostMapping
    public ResponseEntity<RoleDTO> createRole(@Valid @RequestBody CreateRoleRequestDTO request) {
        capabilityChecker.requireCapability("STAFF_CREATE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return ResponseEntity.ok(roleService.createRole(request.getName(), restaurantId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteRole(@PathVariable Long id) {
        capabilityChecker.requireCapability("STAFF_CREATE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        roleService.deleteRole(id, restaurantId);
        return ResponseEntity.ok(Map.of("message", "Role deleted successfully"));
    }

    @PutMapping("/{id}/capabilities")
    public ResponseEntity<Map<String, String>> updateRoleCapabilities(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoleCapabilitiesRequestDTO request) {
        capabilityChecker.requireCapability("STAFF_UPDATE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        roleService.updateRoleCapabilities(id, request.getCapabilityIds(), restaurantId);
        return ResponseEntity.ok(Map.of("message", "Role capabilities updated successfully"));
    }
}
