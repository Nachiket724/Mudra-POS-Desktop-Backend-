package com.smartserve.restaurant.controller;

import com.smartserve.restaurant.dto.TableResponseDTO;
import com.smartserve.restaurant.entity.RestaurantTable;
import com.smartserve.restaurant.service.TableService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tables")
@RequiredArgsConstructor
public class TableController {

    private final TableService tableService;

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<String> createTable(@RequestParam String tableNumber) {
        tableService.createTable(tableNumber);
        return ResponseEntity.ok("Table created successfully");
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'STAFF')")
    public ResponseEntity<List<TableResponseDTO>> getTables() {
        return ResponseEntity.ok(tableService.getTables());
    }
}
