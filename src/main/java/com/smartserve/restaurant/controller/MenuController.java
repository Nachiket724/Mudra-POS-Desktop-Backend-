package com.smartserve.restaurant.controller;

import com.smartserve.restaurant.dto.MenuRequestDTO;
import com.smartserve.restaurant.dto.MenuResponseDTO;
import com.smartserve.restaurant.service.MenuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/menus")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    @PostMapping("/{restaurantId}")
    @PreAuthorize("hasRole('OWNER')")
    public MenuResponseDTO createMenu(@RequestBody MenuRequestDTO menuRequestDTO) {
        return menuService.createMenu(menuRequestDTO);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'STAFF')")
    public List<MenuResponseDTO> getAll() {
        return menuService.getAllMenus();
    }
}
