package com.smartserve.restaurant.service;

import com.smartserve.restaurant.dto.RestaurantResponseDTO;
import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RestaurantService {

    private final RestaurantRepository repository;

    public RestaurantResponseDTO getMyRestaurant() {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        log.debug("Fetching restaurant: id={}", restaurantId);

        Restaurant restaurant = repository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        return RestaurantResponseDTO.builder()
                .id(restaurant.getId())
                .name(restaurant.getName())
                .ownerName(restaurant.getOwnerName())
                .city(restaurant.getCity())
                .phone(restaurant.getPhone())
                .active(restaurant.getActive())
                .build();
    }
}
