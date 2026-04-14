package com.smartserve.restaurant.controller;

import com.smartserve.restaurant.dto.DishRequestDTO;
import com.smartserve.restaurant.dto.DishResponseDTO;
import com.smartserve.restaurant.service.DishService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dishes")
@RequiredArgsConstructor
public class DishController {

    private final DishService dishService;

    @PostMapping("/{menuId}")
    @PreAuthorize("hasRole('OWNER')")
    public DishResponseDTO createDish(@Valid @PathVariable Long menuId, @RequestBody DishRequestDTO dishRequestDTO) {
        return dishService.createDish(menuId, dishRequestDTO);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'STAFF')")
    public List<DishResponseDTO> getAll() {
        return dishService.getAllDishes();
    }
}
