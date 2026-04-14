package com.smartserve.restaurant.operations.controller;

import com.smartserve.restaurant.dto.MenuResponseDTO;
import com.smartserve.restaurant.operations.service.OperationalMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Staff-facing menu operations controller.
 * Capability checks are enforced in the service layer.
 */
@RestController
@RequestMapping("/api/staff/menus")
@RequiredArgsConstructor
public class StaffMenuController {

    private final OperationalMenuService menuService;

    @GetMapping
    public ResponseEntity<List<MenuResponseDTO>> getMenus() {
        return ResponseEntity.ok(menuService.viewMenus());
    }

    @PostMapping
    public ResponseEntity<MenuResponseDTO> createMenu(@RequestParam("name") String name) {
        return ResponseEntity.ok(menuService.createMenu(name));
    }

    @PutMapping("/{menuId}/toggle-active")
    public ResponseEntity<MenuResponseDTO> toggleMenuActive(@PathVariable Long menuId) {
        return ResponseEntity.ok(menuService.toggleMenuActive(menuId));
    }
}
