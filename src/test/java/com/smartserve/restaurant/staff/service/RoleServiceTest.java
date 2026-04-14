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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private RoleCapabilityRepository roleCapabilityRepository;

    @Mock
    private CapabilityRepository capabilityRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private CapabilityChecker capabilityChecker;

    @InjectMocks
    private RoleService roleService;

    private Restaurant restaurant;
    private RoleEntity systemRole;
    private RoleEntity customRole;

    @BeforeEach
    void setUp() {
        restaurant = Restaurant.builder().id(1L).name("Test Restaurant").build();

        systemRole = RoleEntity.builder()
                .id(1L).name("OWNER").restaurant(restaurant).systemRole(true).build();

        customRole = RoleEntity.builder()
                .id(10L).name("CUSTOM_ROLE").restaurant(restaurant).systemRole(false).build();
    }

    @Test
    void getRolesForRestaurant_returnsRolesForRestaurant() {
        when(roleEntityRepository.findByRestaurantId(1L)).thenReturn(List.of(systemRole, customRole));
        when(roleCapabilityRepository.findByRoleId(anyLong())).thenReturn(Collections.emptyList());

        List<RoleDTO> roles = roleService.getRolesForRestaurant(1L);

        assertEquals(2, roles.size());
        assertEquals("OWNER", roles.get(0).getName());
        assertTrue(roles.get(0).isSystemRole());
        assertEquals("CUSTOM_ROLE", roles.get(1).getName());
        assertFalse(roles.get(1).isSystemRole());
    }

    @Test
    void createRole_createsCustomRole() {
        when(roleEntityRepository.existsByNameAndRestaurantId("NEW_ROLE", 1L)).thenReturn(false);
        when(restaurantRepository.findById(1L)).thenReturn(Optional.of(restaurant));
        when(roleEntityRepository.save(any(RoleEntity.class))).thenAnswer(invocation -> {
            RoleEntity saved = invocation.getArgument(0);
            saved.setId(20L);
            return saved;
        });
        when(roleCapabilityRepository.findByRoleId(20L)).thenReturn(Collections.emptyList());

        RoleDTO result = roleService.createRole("NEW_ROLE", 1L);

        assertEquals("NEW_ROLE", result.getName());
        assertFalse(result.isSystemRole());
        assertTrue(result.getCapabilityIds().isEmpty());
        verify(roleEntityRepository).save(any(RoleEntity.class));
    }

    @Test
    void createRole_throwsOnDuplicateName() {
        when(roleEntityRepository.existsByNameAndRestaurantId("OWNER", 1L)).thenReturn(true);

        assertThrows(DuplicateRoleException.class, () -> roleService.createRole("OWNER", 1L));
        verify(roleEntityRepository, never()).save(any());
    }

    @Test
    void deleteRole_deletesCustomRole() {
        when(roleEntityRepository.findById(10L)).thenReturn(Optional.of(customRole));

        roleService.deleteRole(10L, 1L);

        verify(roleCapabilityRepository).deleteByRoleId(10L);
        verify(roleEntityRepository).delete(customRole);
    }

    @Test
    void deleteRole_throwsOnSystemRole() {
        when(roleEntityRepository.findById(1L)).thenReturn(Optional.of(systemRole));

        assertThrows(IllegalOperationException.class, () -> roleService.deleteRole(1L, 1L));
        verify(roleEntityRepository, never()).delete(any());
    }

    @Test
    void deleteRole_throwsWhenRoleNotInRestaurant() {
        Restaurant otherRestaurant = Restaurant.builder().id(2L).build();
        RoleEntity otherRole = RoleEntity.builder()
                .id(5L).name("OTHER").restaurant(otherRestaurant).systemRole(false).build();
        when(roleEntityRepository.findById(5L)).thenReturn(Optional.of(otherRole));

        assertThrows(ResourceNotFoundException.class, () -> roleService.deleteRole(5L, 1L));
    }

    @Test
    void updateRoleCapabilities_updatesAndEvictsCache() {
        CapabilityEntity cap1 = CapabilityEntity.builder().id(1L).name("ORDER_VIEW").build();
        CapabilityEntity cap2 = CapabilityEntity.builder().id(2L).name("ORDER_CREATE").build();

        when(roleEntityRepository.findById(10L)).thenReturn(Optional.of(customRole));
        when(capabilityRepository.findById(1L)).thenReturn(Optional.of(cap1));
        when(capabilityRepository.findById(2L)).thenReturn(Optional.of(cap2));

        roleService.updateRoleCapabilities(10L, Set.of(1L, 2L), 1L);

        verify(roleCapabilityRepository).deleteByRoleId(10L);
        verify(roleCapabilityRepository, times(2)).save(any(RoleCapability.class));
        verify(capabilityChecker).evictRoleCache(10L);
    }

    @Test
    void updateRoleCapabilities_throwsOnInvalidCapability() {
        when(roleEntityRepository.findById(10L)).thenReturn(Optional.of(customRole));
        when(capabilityRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> roleService.updateRoleCapabilities(10L, Set.of(999L), 1L));
    }
}
