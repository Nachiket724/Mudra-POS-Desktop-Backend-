package com.smartserve.restaurant.operations.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponseDTO {
    private Long id;
    private String tableNumber;
    private String customerPhone;
    private String orderStatus;
    private String paymentStatus;
    private BigDecimal totalAmount;
    private List<OrderItemDTO> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemDTO {
        private Long dishId;
        private String dishName;
        private Integer quantity;
        private BigDecimal price;
    }
}
