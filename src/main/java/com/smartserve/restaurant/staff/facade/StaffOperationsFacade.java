package com.smartserve.restaurant.staff.facade;

import com.smartserve.restaurant.dto.DishResponseDTO;
import com.smartserve.restaurant.dto.MenuResponseDTO;
import com.smartserve.restaurant.entity.OrderStatus;
import com.smartserve.restaurant.entity.RestaurantTable;
import com.smartserve.restaurant.operations.dto.CreateOrderRequestDTO;
import com.smartserve.restaurant.operations.dto.OrderResponseDTO;
import com.smartserve.restaurant.staff.dto.AttendanceDaySummaryDTO;
import com.smartserve.restaurant.staff.dto.AttendanceSessionDTO;
import com.smartserve.restaurant.staff.dto.StaffResponseDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * Facade interface for staff operations.
 * Designed for future microservice extraction.
 * 
 * This interface defines the contract for staff-related operations
 * that can be consumed by other modules without direct dependency
 * on staff implementation details.
 */
public interface StaffOperationsFacade {

    /**
     * Get current user's profile.
     */
    StaffResponseDTO getMyProfile();

    /**
     * Clock in for current staff member.
     */
    AttendanceSessionDTO clockIn();

    /**
     * Clock out for current staff member.
     */
    AttendanceSessionDTO clockOut();

    /**
     * Get own attendance history for a date range.
     */
    List<AttendanceDaySummaryDTO> getMyAttendance(LocalDate from, LocalDate to);

    // --- Order operations ---

    /**
     * Get orders filtered by status.
     */
    List<OrderResponseDTO> getOrders(OrderStatus status);

    /**
     * Create a new order.
     */
    OrderResponseDTO createOrder(CreateOrderRequestDTO request);

    /**
     * Cancel an order.
     */
    OrderResponseDTO cancelOrder(Long orderId);

    // --- Table operations ---

    /**
     * View all tables for the current restaurant.
     */
    List<RestaurantTable> viewTables();

    /**
     * Open a table.
     */
    RestaurantTable openTable(Long tableId);

    /**
     * Close a table.
     */
    RestaurantTable closeTable(Long tableId);

    // --- Menu operations ---

    /**
     * View all menus for the current restaurant.
     */
    List<MenuResponseDTO> viewMenus();

    // --- Dish operations ---

    /**
     * Get all dishes for the current restaurant.
     */
    List<DishResponseDTO> getDishes();

    /**
     * Mark a dish as out of stock.
     */
    DishResponseDTO markOutOfStock(Long dishId);
}
