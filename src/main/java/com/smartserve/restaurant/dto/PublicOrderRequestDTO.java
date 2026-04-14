package com.smartserve.restaurant.dto;

import lombok.Data;

import java.util.List;

@Data
public class PublicOrderRequestDTO {

    private String sessionToken;
    private List<OrderItemRequest> items;

    @Data
    public static class OrderItemRequest {
        private Long dishId;
        private Integer quantity;
    }
}
