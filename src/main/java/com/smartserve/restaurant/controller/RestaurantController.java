package com.smartserve.restaurant.controller;

import com.smartserve.restaurant.dto.RestaurantResponseDTO;
import com.smartserve.restaurant.service.RestaurantService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService service;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('OWNER', 'STAFF')")
    public RestaurantResponseDTO getMyRestaurant() {
        return service.getMyRestaurant();
    }
}
