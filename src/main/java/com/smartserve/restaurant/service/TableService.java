package com.smartserve.restaurant.service;

import com.smartserve.restaurant.dto.TableResponseDTO;
import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.entity.RestaurantTable;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.repository.RestaurantTableRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class TableService {

    private final RestaurantTableRepository restaurantTableRepository;
    private final RestaurantRepository restaurantRepository;

    @Transactional
    public void createTable(String tableNumber) {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        RestaurantTable table = RestaurantTable.builder()
                .tableNumber(tableNumber)
                .token(generateToken())
                .active(true)
                .restaurant(restaurant)
                .build();
        restaurantTableRepository.save(table);

        log.info("Table created: number={}, restaurantId={}", tableNumber, restaurantId);
    }

    public List<TableResponseDTO> getTables() {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        log.debug("Fetching tables for restaurantId={}", restaurantId);
        return restaurantTableRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(table -> TableResponseDTO.builder()
                        .id(table.getId())
                        .tableNumber(table.getTableNumber())
                        .token(table.getToken())
                        .active(table.getActive())
                        .build())
                .toList();
    }

    private String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
