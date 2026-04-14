package com.smartserve.restaurant.operations.service;

import com.smartserve.restaurant.entity.RestaurantTable;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.RestaurantTableRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Operational table service for staff operations.
 * Handles table lifecycle with capability checks and tenant isolation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OperationalTableService {

    private final RestaurantTableRepository tableRepository;
    private final CapabilityChecker capabilityChecker;

    /**
     * Get all tables for current restaurant.
     */
    public List<RestaurantTable> viewTables() {
        capabilityChecker.requireCapability("TABLE_VIEW");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return tableRepository.findByRestaurantId(restaurantId);
    }

    /**
     * Open a table by setting active=true.
     */
    @Transactional
    public RestaurantTable openTable(Long tableId) {
        capabilityChecker.requireCapability("TABLE_OPEN");
        RestaurantTable table = findTableForCurrentRestaurant(tableId);
        table.setActive(true);
        tableRepository.save(table);
        log.info("Table opened: tableId={}, restaurantId={}", tableId, table.getRestaurant().getId());
        return table;
    }

    /**
     * Close a table by setting active=false.
     */
    @Transactional
    public RestaurantTable closeTable(Long tableId) {
        capabilityChecker.requireCapability("TABLE_CLOSE");
        RestaurantTable table = findTableForCurrentRestaurant(tableId);
        table.setActive(false);
        tableRepository.save(table);
        log.info("Table closed: tableId={}, restaurantId={}", tableId, table.getRestaurant().getId());
        return table;
    }

    /**
     * Transfer a table by updating its table number.
     */
    @Transactional
    public RestaurantTable transferTable(Long tableId, String newTableNumber) {
        capabilityChecker.requireCapability("TABLE_TRANSFER");
        RestaurantTable table = findTableForCurrentRestaurant(tableId);
        String oldNumber = table.getTableNumber();
        table.setTableNumber(newTableNumber);
        tableRepository.save(table);
        log.info("Table transferred: tableId={}, {} -> {}, restaurantId={}",
                tableId, oldNumber, newTableNumber, table.getRestaurant().getId());
        return table;
    }

    /**
     * Merge tables by deactivating the source table.
     */
    @Transactional
    public RestaurantTable mergeTables(Long sourceTableId, Long targetTableId) {
        capabilityChecker.requireCapability("TABLE_MERGE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        RestaurantTable source = tableRepository.findByIdAndRestaurantId(sourceTableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Source table not found"));
        // Validate target exists in same restaurant
        tableRepository.findByIdAndRestaurantId(targetTableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Target table not found"));

        source.setActive(false);
        tableRepository.save(source);
        log.info("Tables merged: source={} deactivated, target={}, restaurantId={}",
                sourceTableId, targetTableId, restaurantId);
        return source;
    }

    private RestaurantTable findTableForCurrentRestaurant(Long tableId) {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return tableRepository.findByIdAndRestaurantId(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
    }
}
