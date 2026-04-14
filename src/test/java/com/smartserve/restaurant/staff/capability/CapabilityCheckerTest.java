package com.smartserve.restaurant.staff.capability;

import com.smartserve.restaurant.entity.User;
import com.smartserve.restaurant.staff.capability.entity.CapabilityEntity;
import com.smartserve.restaurant.staff.capability.entity.RoleCapability;
import com.smartserve.restaurant.staff.capability.repository.RoleCapabilityRepository;
import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import com.smartserve.restaurant.staff.exception.InsufficientCapabilityException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CapabilityCheckerTest {

    @Mock
    private RoleCapabilityRepository roleCapabilityRepository;

    @InjectMocks
    private CapabilityChecker capabilityChecker;

    private User ownerUser;
    private User staffUser;

    @BeforeEach
    void setUp() {
        RoleEntity ownerRole = RoleEntity.builder().id(1L).name("OWNER").build();
        ownerUser = User.builder().id(1L).name("Owner").roleEntity(ownerRole).build();

        RoleEntity waiterRole = RoleEntity.builder().id(2L).name("WAITER").build();
        staffUser = User.builder().id(2L).name("Waiter").roleEntity(waiterRole).build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setCurrentUser(User user) {
        var auth = new UsernamePasswordAuthenticationToken(user, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void requireCapability_ownerBypassesAllChecks() {
        setCurrentUser(ownerUser);

        assertDoesNotThrow(() -> capabilityChecker.requireCapability("ORDER_CREATE"));
        assertDoesNotThrow(() -> capabilityChecker.requireCapability("ANYTHING"));

        verifyNoInteractions(roleCapabilityRepository);
    }

    @Test
    void requireCapability_staffWithCapabilityPasses() {
        setCurrentUser(staffUser);

        CapabilityEntity cap = CapabilityEntity.builder().id(1L).name("ORDER_VIEW").build();
        RoleCapability rc = RoleCapability.builder().id(1L).capability(cap).build();
        when(roleCapabilityRepository.findByRoleId(2L)).thenReturn(List.of(rc));

        assertDoesNotThrow(() -> capabilityChecker.requireCapability("ORDER_VIEW"));
    }

    @Test
    void requireCapability_staffWithoutCapabilityThrows() {
        setCurrentUser(staffUser);

        when(roleCapabilityRepository.findByRoleId(2L)).thenReturn(Collections.emptyList());

        InsufficientCapabilityException ex = assertThrows(
                InsufficientCapabilityException.class,
                () -> capabilityChecker.requireCapability("STAFF_CREATE")
        );
        assertTrue(ex.getMessage().contains("STAFF_CREATE"));
    }

    @Test
    void hasCapability_ownerAlwaysTrue() {
        assertTrue(capabilityChecker.hasCapability(ownerUser, "ORDER_VIEW"));
        assertTrue(capabilityChecker.hasCapability(ownerUser, "NONEXISTENT"));

        verifyNoInteractions(roleCapabilityRepository);
    }

    @Test
    void hasCapability_staffWithCapabilityReturnsTrue() {
        CapabilityEntity cap = CapabilityEntity.builder().id(1L).name("ORDER_VIEW").build();
        RoleCapability rc = RoleCapability.builder().id(1L).capability(cap).build();
        when(roleCapabilityRepository.findByRoleId(2L)).thenReturn(List.of(rc));

        assertTrue(capabilityChecker.hasCapability(staffUser, "ORDER_VIEW"));
    }

    @Test
    void hasCapability_staffWithoutCapabilityReturnsFalse() {
        when(roleCapabilityRepository.findByRoleId(2L)).thenReturn(Collections.emptyList());

        assertFalse(capabilityChecker.hasCapability(staffUser, "STAFF_CREATE"));
    }

    @Test
    void hasCapability_userWithNullRoleReturnsFalse() {
        User noRoleUser = User.builder().id(3L).name("NoRole").build();

        assertFalse(capabilityChecker.hasCapability(noRoleUser, "ORDER_VIEW"));
    }

    @Test
    void getCapabilitiesForRole_returnsCapabilityNames() {
        CapabilityEntity cap1 = CapabilityEntity.builder().id(1L).name("ORDER_VIEW").build();
        CapabilityEntity cap2 = CapabilityEntity.builder().id(2L).name("ORDER_CREATE").build();
        RoleCapability rc1 = RoleCapability.builder().id(1L).capability(cap1).build();
        RoleCapability rc2 = RoleCapability.builder().id(2L).capability(cap2).build();
        when(roleCapabilityRepository.findByRoleId(2L)).thenReturn(List.of(rc1, rc2));

        Set<String> capabilities = capabilityChecker.getCapabilitiesForRole(2L);

        assertEquals(Set.of("ORDER_VIEW", "ORDER_CREATE"), capabilities);
    }

    @Test
    void getCapabilitiesForRole_emptyWhenNoMappings() {
        when(roleCapabilityRepository.findByRoleId(99L)).thenReturn(Collections.emptyList());

        Set<String> capabilities = capabilityChecker.getCapabilitiesForRole(99L);

        assertTrue(capabilities.isEmpty());
    }
}
