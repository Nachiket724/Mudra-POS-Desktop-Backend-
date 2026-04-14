package com.smartserve.restaurant.operations.controller;

import com.smartserve.restaurant.dto.DishResponseDTO;
import com.smartserve.restaurant.operations.service.OperationalDishService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Staff-facing dish operations controller.
 * Capability checks are enforced in the service layer.
 */
@RestController
@RequestMapping("/api/staff/dishes")
@RequiredArgsConstructor
public class StaffDishController {

    private final OperationalDishService dishService;

    @GetMapping
    public ResponseEntity<List<DishResponseDTO>> getDishes() {
        return ResponseEntity.ok(dishService.getAllDishes());
    }

    @PutMapping("/{dishId}/toggle-availability")
    public ResponseEntity<DishResponseDTO> toggleAvailability(@PathVariable Long dishId) {
        return ResponseEntity.ok(dishService.toggleDishAvailability(dishId));
    }

    @PutMapping("/{dishId}/out-of-stock")
    public ResponseEntity<DishResponseDTO> markOutOfStock(@PathVariable Long dishId) {
        return ResponseEntity.ok(dishService.markOutOfStock(dishId));
    }
}
