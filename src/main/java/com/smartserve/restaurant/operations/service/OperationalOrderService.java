package com.smartserve.restaurant.operations.service;

import com.smartserve.restaurant.entity.*;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.operations.dto.CreateOrderRequestDTO;
import com.smartserve.restaurant.operations.dto.OrderResponseDTO;
import com.smartserve.restaurant.order.OrderRepository;
import com.smartserve.restaurant.repository.DishRepository;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Operational order service for staff operations.
 * Enforces capability checks and tenant isolation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OperationalOrderService {

    private final OrderRepository orderRepository;
    private final CapabilityChecker capabilityChecker;
    private final RestaurantRepository restaurantRepository;
    private final DishRepository dishRepository;

    /**
     * Get orders by status with capability and tenant validation.
     */
    public List<OrderResponseDTO> getOrdersByStatus(OrderStatus status) {
        capabilityChecker.requireCapability("ORDER_VIEW");
        
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        log.debug("Fetching orders: restaurantId={}, status={}", restaurantId, status);
        
        return orderRepository.findByRestaurantIdAndOrderStatus(restaurantId, status)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Get all orders for current restaurant.
     */
    public List<OrderResponseDTO> getAllOrders() {
        capabilityChecker.requireCapability("ORDER_VIEW");
        
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return orderRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Update order status with capability and tenant validation.
     */
    @Transactional
    public OrderResponseDTO updateOrderStatus(Long orderId, OrderStatus newStatus) {
        capabilityChecker.requireCapability("ORDER_UPDATE");
        
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        
        Order order = orderRepository.findByIdAndRestaurantId(orderId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        OrderStatus previousStatus = order.getOrderStatus();
        order.setOrderStatus(newStatus);
        orderRepository.save(order);

        log.info("Order status updated: orderId={}, {} -> {}, restaurantId={}, userId={}",
                orderId, previousStatus, newStatus, restaurantId, SecurityUtil.getCurrentUser().getId());

        return toDTO(order);
    }

    /**
     * Create a new order for the current restaurant.
     */
    @Transactional
    public OrderResponseDTO createOrder(CreateOrderRequestDTO request) {
        capabilityChecker.requireCapability("ORDER_CREATE");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        Order order = Order.builder()
                .restaurant(restaurant)
                .tableNumber(request.getTableNumber())
                .customerPhone(request.getCustomerPhone())
                .orderStatus(OrderStatus.CREATED)
                .totalAmount(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();

        if (request.getItems() != null) {
            BigDecimal total = BigDecimal.ZERO;
            for (CreateOrderRequestDTO.OrderItemRequestDTO itemReq : request.getItems()) {
                Dish dish = dishRepository.findByIdAndMenuRestaurantId(itemReq.getDishId(), restaurantId)
                        .orElseThrow(() -> new ResourceNotFoundException("Dish not found"));

                OrderItem item = OrderItem.builder()
                        .order(order)
                        .dish(dish)
                        .quantity(itemReq.getQuantity())
                        .price(dish.getPrice())
                        .build();
                order.getItems().add(item);
                total = total.add(dish.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity())));
            }
            order.setTotalAmount(total);
        }

        orderRepository.save(order);

        log.info("Order created: orderId={}, restaurantId={}, userId={}",
                order.getId(), restaurantId, SecurityUtil.getCurrentUser().getId());

        return toDTO(order);
    }

    /**
     * Cancel an order by setting its status to CANCELLED.
     */
    @Transactional
    public OrderResponseDTO cancelOrder(Long orderId) {
        capabilityChecker.requireCapability("ORDER_CANCEL");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        Order order = orderRepository.findByIdAndRestaurantId(orderId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        OrderStatus previousStatus = order.getOrderStatus();
        order.setOrderStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        log.info("Order cancelled: orderId={}, {} -> CANCELLED, restaurantId={}, userId={}",
                orderId, previousStatus, restaurantId, SecurityUtil.getCurrentUser().getId());

        return toDTO(order);
    }

    private OrderResponseDTO toDTO(Order order) {
        List<OrderResponseDTO.OrderItemDTO> items = order.getItems().stream()
                .map(item -> OrderResponseDTO.OrderItemDTO.builder()
                        .dishId(item.getDish().getId())
                        .dishName(item.getDish().getName())
                        .quantity(item.getQuantity())
                        .price(item.getPrice())
                        .build())
                .toList();

        return OrderResponseDTO.builder()
                .id(order.getId())
                .tableNumber(order.getTableNumber())
                .customerPhone(order.getCustomerPhone())
                .orderStatus(order.getOrderStatus().name())
                .paymentStatus(order.getPaymentStatus() != null ? order.getPaymentStatus().name() : null)
                .totalAmount(order.getTotalAmount())
                .items(items)
                .build();
    }
}
