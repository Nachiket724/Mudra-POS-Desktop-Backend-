package com.smartserve.restaurant.operations.service;

import com.smartserve.restaurant.dto.DishResponseDTO;
import com.smartserve.restaurant.entity.Dish;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.DishRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Operational dish service for staff operations.
 * Handles dish availability toggling with capability checks.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OperationalDishService {

    private final DishRepository dishRepository;
    private final CapabilityChecker capabilityChecker;

    /**
     * Get all dishes for current restaurant.
     */
    public List<DishResponseDTO> getAllDishes() {
        capabilityChecker.requireCapability("DISH_VIEW");
        
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return dishRepository.findByMenuRestaurantId(restaurantId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Toggle dish availability with capability and tenant validation.
     */
    @Transactional
    public DishResponseDTO toggleDishAvailability(Long dishId) {
        capabilityChecker.requireCapability("DISH_TOGGLE_AVAILABILITY");
        
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        
        Dish dish = dishRepository.findByIdAndMenuRestaurantId(dishId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Dish not found"));

        boolean previousState = dish.getAvailable();
        dish.setAvailable(!previousState);
        dishRepository.save(dish);

        log.info("Dish availability toggled: dishId={}, {} -> {}, restaurantId={}, userId={}",
                dishId, previousState, dish.getAvailable(), restaurantId, SecurityUtil.getCurrentUser().getId());

        return toDTO(dish);
    }

    /**
     * Mark a dish as out of stock with capability and tenant validation.
     */
    @Transactional
    public DishResponseDTO markOutOfStock(Long dishId) {
        capabilityChecker.requireCapability("DISH_MARK_OUT_OF_STOCK");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        Dish dish = dishRepository.findByIdAndMenuRestaurantId(dishId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Dish not found"));

        dish.setAvailable(false);
        dishRepository.save(dish);

        log.info("Dish marked out of stock: dishId={}, restaurantId={}, userId={}",
                dishId, restaurantId, SecurityUtil.getCurrentUser().getId());

        return toDTO(dish);
    }


    private DishResponseDTO toDTO(Dish dish) {
        return DishResponseDTO.builder()
                .id(dish.getId())
                .name(dish.getName())
                .price(dish.getPrice())
                .category(dish.getCategory())
                .available(dish.getAvailable())
                .build();
    }
}
