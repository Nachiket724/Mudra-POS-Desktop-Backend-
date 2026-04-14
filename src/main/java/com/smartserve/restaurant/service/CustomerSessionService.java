package com.smartserve.restaurant.service;

import com.smartserve.restaurant.entity.CustomerSession;
import com.smartserve.restaurant.entity.RestaurantTable;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.CustomerSessionRepository;
import com.smartserve.restaurant.repository.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerSessionService {

    private final RestaurantTableRepository restaurantTableRepository;
    private final CustomerSessionRepository customerSessionRepository;

    @Transactional
    public String startSession(String token, String phone) {
        RestaurantTable restaurantTable = restaurantTableRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        String sessionToken = UUID.randomUUID().toString().replace("-", "");

        CustomerSession customerSession = CustomerSession.builder()
                .phone(phone)
                .tableNumber(restaurantTable.getTableNumber())
                .sessionToken(sessionToken)
                .restaurant(restaurantTable.getRestaurant())
                .active(true)
                .build();
        customerSessionRepository.save(customerSession);

        log.info("Customer session started: table={}, restaurantId={}",
                restaurantTable.getTableNumber(), restaurantTable.getRestaurant().getId());

        return sessionToken;
    }
}
