package com.smartserve.restaurant.service;

import com.smartserve.restaurant.dto.PublicOrderRequestDTO;
import com.smartserve.restaurant.entity.*;
import com.smartserve.restaurant.exception.InvalidSessionException;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.exception.UnauthorizedAccessException;
import com.smartserve.restaurant.order.OrderRepository;
import com.smartserve.restaurant.repository.CustomerSessionRepository;
import com.smartserve.restaurant.repository.DishRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final CustomerSessionRepository customerSessionRepository;
    private final DishRepository dishRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public String placeOrder(PublicOrderRequestDTO publicOrderRequestDTO) {
        CustomerSession customerSession = customerSessionRepository
                .findBySessionToken(publicOrderRequestDTO.getSessionToken())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        if (!customerSession.getActive()) {
            throw new InvalidSessionException("Session is not active");
        }

        Order order = Order.builder()
                .restaurant(customerSession.getRestaurant())
                .tableNumber(customerSession.getTableNumber())
                .customerPhone(customerSession.getPhone())
                .orderStatus(OrderStatus.CREATED)
                .build();

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (PublicOrderRequestDTO.OrderItemRequest item : publicOrderRequestDTO.getItems()) {
            Dish dish = dishRepository.findById(item.getDishId())
                    .orElseThrow(() -> new ResourceNotFoundException("Dish not found"));

            OrderItem orderItem = new OrderItem();
            orderItem.setDish(dish);
            orderItem.setQuantity(item.getQuantity());
            orderItem.setPrice(dish.getPrice());
            orderItem.setOrder(order);

            BigDecimal itemTotal = dish.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            total = total.add(itemTotal);
            orderItems.add(orderItem);
        }

        order.setItems(orderItems);
        order.setTotalAmount(total);
        orderRepository.save(order);

        log.info("Order placed: restaurantId={}, table={}, total={}",
                customerSession.getRestaurant().getId(), customerSession.getTableNumber(), total);

        return "Order placed successfully";
    }

    public List<Order> getOrdersByStatus(OrderStatus orderStatus) {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        log.debug("Fetching orders: restaurantId={}, status={}", restaurantId, orderStatus);
        return orderRepository.findByRestaurantIdAndOrderStatus(restaurantId, orderStatus);
    }

    @Transactional
    public void updateOrderStatus(Long orderId, OrderStatus status) {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getRestaurant().getId().equals(restaurantId)) {
            throw new UnauthorizedAccessException("Order does not belong to your restaurant");
        }

        OrderStatus previousStatus = order.getOrderStatus();
        order.setOrderStatus(status);
        orderRepository.save(order);

        log.info("Order status updated: orderId={}, {} -> {}, restaurantId={}",
                orderId, previousStatus, status, restaurantId);
    }
}
