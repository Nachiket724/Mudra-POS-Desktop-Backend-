package com.smartserve.restaurant.operations.controller;

import com.smartserve.restaurant.entity.RestaurantTable;
import com.smartserve.restaurant.operations.service.OperationalTableService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Staff-facing table operations controller.
 * Capability checks are enforced in the service layer.
 */
@RestController
@RequestMapping("/api/staff/tables")
@RequiredArgsConstructor
public class StaffTableController {

    private final OperationalTableService tableService;

    @GetMapping
    public ResponseEntity<List<RestaurantTable>> getTables() {
        return ResponseEntity.ok(tableService.viewTables());
    }

    @PutMapping("/{tableId}/open")
    public ResponseEntity<RestaurantTable> openTable(@PathVariable Long tableId) {
        return ResponseEntity.ok(tableService.openTable(tableId));
    }

    @PutMapping("/{tableId}/close")
    public ResponseEntity<RestaurantTable> closeTable(@PathVariable Long tableId) {
        return ResponseEntity.ok(tableService.closeTable(tableId));
    }

    @PutMapping("/{tableId}/transfer")
    public ResponseEntity<RestaurantTable> transferTable(
            @PathVariable Long tableId,
            @RequestParam("newTableNumber") String newTableNumber) {
        return ResponseEntity.ok(tableService.transferTable(tableId, newTableNumber));
    }

    @PutMapping("/{sourceId}/merge/{targetId}")
    public ResponseEntity<RestaurantTable> mergeTables(
            @PathVariable Long sourceId,
            @PathVariable Long targetId) {
        return ResponseEntity.ok(tableService.mergeTables(sourceId, targetId));
    }
}
