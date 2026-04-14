package com.smartserve.restaurant.staff.capability;

import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.staff.capability.entity.CapabilityEntity;
import com.smartserve.restaurant.staff.capability.entity.RoleCapability;
import com.smartserve.restaurant.staff.capability.repository.CapabilityRepository;
import com.smartserve.restaurant.staff.capability.repository.RoleCapabilityRepository;
import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import com.smartserve.restaurant.staff.domain.repository.RoleEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final CapabilityRepository capabilityRepository;
    private final RoleEntityRepository roleEntityRepository;
    private final RoleCapabilityRepository roleCapabilityRepository;

    private static final List<String> ALL_CAPABILITIES = List.of(
            "PROFILE_VIEW_SELF", "PROFILE_EDIT_SELF", "PROFILE_UPLOAD_PHOTO",
            "ATTENDANCE_SELF", "PASSWORD_CHANGE_SELF",
            "ORDER_VIEW", "ORDER_CREATE", "ORDER_UPDATE", "ORDER_CANCEL",
            "ORDER_ASSIGN_SELF", "ORDER_ADD_NOTE", "ORDER_MARK_PRIORITY",
            "TABLE_VIEW", "TABLE_OPEN", "TABLE_CLOSE", "TABLE_TRANSFER",
            "TABLE_MERGE", "TABLE_UPDATE_GUESTS",
            "MENU_VIEW", "DISH_VIEW", "DISH_TOGGLE_AVAILABILITY",
            "DISH_MARK_OUT_OF_STOCK", "MENU_MANAGE",
            "PROFILE_VIEW_ALL", "ATTENDANCE_VIEW_ALL", "ATTENDANCE_APPROVE_LEAVE",
            "PAYROLL_VIEW_SELF", "PAYROLL_VIEW_ALL", "PAYROLL_MANAGE",
            "STAFF_CREATE", "STAFF_UPDATE", "STAFF_SOFT_DELETE",
            "STAFF_RESTORE", "STAFF_RESET_PASSWORD",
            "CUSTOMER_CREATE", "CUSTOMER_UPDATE", "CUSTOMER_VIEW"
    );

    private static final List<String> COMMON_CAPABILITIES = List.of(
            "PROFILE_VIEW_SELF", "PROFILE_EDIT_SELF", "PROFILE_UPLOAD_PHOTO",
            "ATTENDANCE_SELF", "PASSWORD_CHANGE_SELF"
    );

    private static final Map<String, List<String>> ROLE_CAPABILITIES = new LinkedHashMap<>();

    static {
        // MANAGER: common + most capabilities except ORDER_ASSIGN_SELF, MENU_MANAGE
        ROLE_CAPABILITIES.put("MANAGER", List.of(
                "PROFILE_VIEW_SELF", "PROFILE_EDIT_SELF", "PROFILE_UPLOAD_PHOTO",
                "ATTENDANCE_SELF", "PASSWORD_CHANGE_SELF",
                "ORDER_VIEW", "ORDER_CREATE", "ORDER_UPDATE", "ORDER_CANCEL",
                "ORDER_ADD_NOTE", "ORDER_MARK_PRIORITY",
                "TABLE_VIEW", "TABLE_OPEN", "TABLE_CLOSE", "TABLE_TRANSFER",
                "TABLE_MERGE", "TABLE_UPDATE_GUESTS",
                "MENU_VIEW", "DISH_VIEW", "DISH_TOGGLE_AVAILABILITY", "DISH_MARK_OUT_OF_STOCK",
                "PROFILE_VIEW_ALL", "ATTENDANCE_VIEW_ALL", "ATTENDANCE_APPROVE_LEAVE",
                "PAYROLL_VIEW_SELF", "PAYROLL_VIEW_ALL", "PAYROLL_MANAGE",
                "STAFF_CREATE", "STAFF_UPDATE", "STAFF_SOFT_DELETE",
                "STAFF_RESTORE", "STAFF_RESET_PASSWORD",
                "CUSTOMER_CREATE", "CUSTOMER_UPDATE", "CUSTOMER_VIEW"
        ));

        // WAITER: common + order/table/menu view + customer
        ROLE_CAPABILITIES.put("WAITER", List.of(
                "PROFILE_VIEW_SELF", "PROFILE_EDIT_SELF", "PROFILE_UPLOAD_PHOTO",
                "ATTENDANCE_SELF", "PASSWORD_CHANGE_SELF",
                "ORDER_VIEW", "ORDER_CREATE", "ORDER_UPDATE",
                "ORDER_ASSIGN_SELF", "ORDER_ADD_NOTE",
                "TABLE_VIEW", "TABLE_OPEN", "TABLE_CLOSE", "TABLE_TRANSFER",
                "TABLE_UPDATE_GUESTS",
                "MENU_VIEW", "DISH_VIEW",
                "PAYROLL_VIEW_SELF",
                "CUSTOMER_CREATE", "CUSTOMER_UPDATE", "CUSTOMER_VIEW"
        ));

        // CHEF: common + order view/update/notes/priority + menu/dish management
        ROLE_CAPABILITIES.put("CHEF", List.of(
                "PROFILE_VIEW_SELF", "PROFILE_EDIT_SELF", "PROFILE_UPLOAD_PHOTO",
                "ATTENDANCE_SELF", "PASSWORD_CHANGE_SELF",
                "ORDER_VIEW", "ORDER_UPDATE", "ORDER_ADD_NOTE", "ORDER_MARK_PRIORITY",
                "MENU_VIEW", "DISH_VIEW", "DISH_TOGGLE_AVAILABILITY", "DISH_MARK_OUT_OF_STOCK",
                "PAYROLL_VIEW_SELF"
        ));

        // CASHIER: common + order/table basics + customer
        ROLE_CAPABILITIES.put("CASHIER", List.of(
                "PROFILE_VIEW_SELF", "PROFILE_EDIT_SELF", "PROFILE_UPLOAD_PHOTO",
                "ATTENDANCE_SELF", "PASSWORD_CHANGE_SELF",
                "ORDER_VIEW", "ORDER_CREATE", "ORDER_UPDATE",
                "TABLE_VIEW", "TABLE_OPEN", "TABLE_CLOSE", "TABLE_UPDATE_GUESTS",
                "MENU_VIEW", "DISH_VIEW",
                "PAYROLL_VIEW_SELF",
                "CUSTOMER_CREATE", "CUSTOMER_UPDATE", "CUSTOMER_VIEW"
        ));
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedCapabilities();
        log.info("DataSeeder: capability seeding complete");
    }

    private void seedCapabilities() {
        for (String capName : ALL_CAPABILITIES) {
            if (!capabilityRepository.existsByName(capName)) {
                capabilityRepository.save(
                        CapabilityEntity.builder()
                                .name(capName)
                                .description(capName.replace("_", " ").toLowerCase())
                                .build()
                );
            }
        }
    }

    @Transactional
    public void seedDefaultRolesForRestaurant(Restaurant restaurant) {
        // Seed OWNER role (no capability mappings needed — OWNER bypasses all checks)
        seedRoleIfAbsent("OWNER", restaurant);

        // Seed other default roles with their capability mappings
        for (Map.Entry<String, List<String>> entry : ROLE_CAPABILITIES.entrySet()) {
            String roleName = entry.getKey();
            List<String> capabilities = entry.getValue();

            RoleEntity role = seedRoleIfAbsent(roleName, restaurant);
            seedRoleCapabilities(role, capabilities);
        }

        log.info("DataSeeder: default roles seeded for restaurant {}", restaurant.getId());
    }

    private RoleEntity seedRoleIfAbsent(String roleName, Restaurant restaurant) {
        return roleEntityRepository.findByNameAndRestaurantId(roleName, restaurant.getId())
                .orElseGet(() -> roleEntityRepository.save(
                        RoleEntity.builder()
                                .name(roleName)
                                .restaurant(restaurant)
                                .systemRole(true)
                                .build()
                ));
    }

    private void seedRoleCapabilities(RoleEntity role, List<String> capabilityNames) {
        List<RoleCapability> existing = roleCapabilityRepository.findByRoleId(role.getId());
        if (!existing.isEmpty()) {
            return; // Already seeded
        }

        for (String capName : capabilityNames) {
            CapabilityEntity capability = capabilityRepository.findByName(capName)
                    .orElseThrow(() -> new IllegalStateException(
                            "Capability not found: " + capName + ". Ensure capabilities are seeded first."));

            roleCapabilityRepository.save(
                    RoleCapability.builder()
                            .role(role)
                            .capability(capability)
                            .build()
            );
        }
    }
}
