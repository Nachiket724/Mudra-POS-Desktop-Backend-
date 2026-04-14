package com.smartserve.restaurant.staff.facade;

import com.smartserve.restaurant.dto.DishResponseDTO;
import com.smartserve.restaurant.dto.MenuResponseDTO;
import com.smartserve.restaurant.entity.OrderStatus;
import com.smartserve.restaurant.entity.RestaurantTable;
import com.smartserve.restaurant.operations.dto.CreateOrderRequestDTO;
import com.smartserve.restaurant.operations.dto.OrderResponseDTO;
import com.smartserve.restaurant.operations.service.OperationalDishService;
import com.smartserve.restaurant.operations.service.OperationalMenuService;
import com.smartserve.restaurant.operations.service.OperationalOrderService;
import com.smartserve.restaurant.operations.service.OperationalTableService;
import com.smartserve.restaurant.staff.attendance.AttendanceService;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import com.smartserve.restaurant.staff.dto.AttendanceDaySummaryDTO;
import com.smartserve.restaurant.staff.dto.AttendanceSessionDTO;
import com.smartserve.restaurant.staff.dto.StaffResponseDTO;
import com.smartserve.restaurant.staff.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Implementation of StaffOperationsFacade.
 * Orchestrates staff operations with capability validation.
 */
@Service
@RequiredArgsConstructor
public class StaffOperationsFacadeImpl implements StaffOperationsFacade {

    private final StaffService staffService;
    private final AttendanceService attendanceService;
    private final CapabilityChecker capabilityChecker;
    private final OperationalOrderService operationalOrderService;
    private final OperationalTableService operationalTableService;
    private final OperationalMenuService operationalMenuService;
    private final OperationalDishService operationalDishService;

    @Override
    public StaffResponseDTO getMyProfile() {
        capabilityChecker.requireCapability("PROFILE_VIEW_SELF");
        return staffService.getMyProfile();
    }

    @Override
    public AttendanceSessionDTO clockIn() {
        return attendanceService.clockIn();
    }

    @Override
    public AttendanceSessionDTO clockOut() {
        return attendanceService.clockOut();
    }

    @Override
    public List<AttendanceDaySummaryDTO> getMyAttendance(LocalDate from, LocalDate to) {
        return attendanceService.getMyAttendance(from, to);
    }

    // --- Order operations ---

    @Override
    public List<OrderResponseDTO> getOrders(OrderStatus status) {
        return operationalOrderService.getOrdersByStatus(status);
    }

    @Override
    public OrderResponseDTO createOrder(CreateOrderRequestDTO request) {
        return operationalOrderService.createOrder(request);
    }

    @Override
    public OrderResponseDTO cancelOrder(Long orderId) {
        return operationalOrderService.cancelOrder(orderId);
    }

    // --- Table operations ---

    @Override
    public List<RestaurantTable> viewTables() {
        return operationalTableService.viewTables();
    }

    @Override
    public RestaurantTable openTable(Long tableId) {
        return operationalTableService.openTable(tableId);
    }

    @Override
    public RestaurantTable closeTable(Long tableId) {
        return operationalTableService.closeTable(tableId);
    }

    // --- Menu operations ---

    @Override
    public List<MenuResponseDTO> viewMenus() {
        return operationalMenuService.viewMenus();
    }

    // --- Dish operations ---

    @Override
    public List<DishResponseDTO> getDishes() {
        return operationalDishService.getAllDishes();
    }

    @Override
    public DishResponseDTO markOutOfStock(Long dishId) {
        return operationalDishService.markOutOfStock(dishId);
    }
}
