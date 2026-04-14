package com.smartserve.restaurant.service;

import com.smartserve.restaurant.dto.DishRequestDTO;
import com.smartserve.restaurant.dto.DishResponseDTO;
import com.smartserve.restaurant.entity.Dish;
import com.smartserve.restaurant.entity.Menu;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.exception.UnauthorizedAccessException;
import com.smartserve.restaurant.repository.DishRepository;
import com.smartserve.restaurant.repository.MenuRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DishService {

    private final DishRepository dishRepository;
    private final MenuRepository menuRepository;

    @Transactional
    public DishResponseDTO createDish(Long menuId, DishRequestDTO dishRequestDTO) {
        Menu menu = menuRepository.findById(menuId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu not found"));

        if (!menu.getRestaurant().getId().equals(SecurityUtil.getCurrentRestaurantId())) {
            throw new UnauthorizedAccessException("Unauthorized access to menu");
        }

        Dish dish = Dish.builder()
                .name(dishRequestDTO.getName())
                .price(dishRequestDTO.getPrice())
                .category(dishRequestDTO.getCategory())
                .available(dishRequestDTO.getAvailable())
                .build();

        dish.setMenu(menu);
        Dish saved = dishRepository.save(dish);

        log.info("Dish created: id={}, name={}, menuId={}", saved.getId(), saved.getName(), menuId);

        return DishResponseDTO.builder()
                .id(saved.getId())
                .name(saved.getName())
                .price(saved.getPrice())
                .category(saved.getCategory())
                .available(saved.getAvailable())
                .build();
    }

    public List<DishResponseDTO> getAllDishes() {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        log.debug("Fetching dishes for restaurantId={}", restaurantId);
        return dishRepository.findByMenuRestaurantId(restaurantId)
                .stream()
                .map(dish -> DishResponseDTO.builder()
                        .id(dish.getId())
                        .name(dish.getName())
                        .price(dish.getPrice())
                        .category(dish.getCategory())
                        .available(dish.getAvailable())
                        .build())
                .toList();
    }
}
