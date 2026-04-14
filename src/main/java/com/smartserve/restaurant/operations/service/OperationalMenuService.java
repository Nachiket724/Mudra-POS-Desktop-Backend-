package com.smartserve.restaurant.operations.service;

import com.smartserve.restaurant.dto.MenuResponseDTO;
import com.smartserve.restaurant.entity.Menu;
import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.MenuRepository;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Operational menu service for staff operations.
 * Handles menu viewing and management with capability checks and tenant isolation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OperationalMenuService {

    private final MenuRepository menuRepository;
    private final RestaurantRepository restaurantRepository;
    private final CapabilityChecker capabilityChecker;

    /**
     * Get all menus for current restaurant.
     */
    public List<MenuResponseDTO> viewMenus() {
        capabilityChecker.requireCapability("MENU_VIEW");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return menuRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Create a new menu for the current restaurant.
     */
    @Transactional
    public MenuResponseDTO createMenu(String name) {
        capabilityChecker.requireCapability("MENU_MANAGE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        Menu menu = Menu.builder()
                .name(name)
                .active(true)
                .restaurant(restaurant)
                .build();
        menuRepository.save(menu);

        log.info("Menu created: menuId={}, name={}, restaurantId={}, userId={}",
                menu.getId(), name, restaurantId, SecurityUtil.getCurrentUser().getId());

        return toDTO(menu);
    }

    /**
     * Toggle menu active status.
     */
    @Transactional
    public MenuResponseDTO toggleMenuActive(Long menuId) {
        capabilityChecker.requireCapability("MENU_MANAGE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        Menu menu = menuRepository.findByIdAndRestaurantId(menuId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu not found"));

        boolean previousState = Boolean.TRUE.equals(menu.getActive());
        menu.setActive(!previousState);
        menuRepository.save(menu);

        log.info("Menu active toggled: menuId={}, {} -> {}, restaurantId={}, userId={}",
                menuId, previousState, menu.getActive(), restaurantId, SecurityUtil.getCurrentUser().getId());

        return toDTO(menu);
    }

    private MenuResponseDTO toDTO(Menu menu) {
        return MenuResponseDTO.builder()
                .id(menu.getId())
                .name(menu.getName())
                .active(menu.getActive())
                .build();
    }
}
