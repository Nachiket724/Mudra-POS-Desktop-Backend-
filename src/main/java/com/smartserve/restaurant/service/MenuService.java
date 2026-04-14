package com.smartserve.restaurant.service;

import com.smartserve.restaurant.dto.MenuRequestDTO;
import com.smartserve.restaurant.dto.MenuResponseDTO;
import com.smartserve.restaurant.entity.Menu;
import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.MenuRepository;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MenuService {

    private final MenuRepository menuRepository;
    private final RestaurantRepository restaurantRepository;

    @Transactional
    public MenuResponseDTO createMenu(MenuRequestDTO menuRequestDTO) {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        Menu menu = Menu.builder()
                .name(menuRequestDTO.getName())
                .active(menuRequestDTO.getActive())
                .build();

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        menu.setRestaurant(restaurant);
        Menu saved = menuRepository.save(menu);

        log.info("Menu created: id={}, name={}, restaurantId={}", saved.getId(), saved.getName(), restaurantId);

        return MenuResponseDTO.builder()
                .id(saved.getId())
                .name(saved.getName())
                .active(saved.getActive())
                .build();
    }

    public List<MenuResponseDTO> getAllMenus() {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        log.debug("Fetching menus for restaurantId={}", restaurantId);
        return menuRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(menu -> MenuResponseDTO.builder()
                        .id(menu.getId())
                        .name(menu.getName())
                        .active(menu.getActive())
                        .build())
                .toList();
    }
}
