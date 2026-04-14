package com.smartserve.restaurant.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RestaurantResponseDTO {

    private Long id;
    private String name;
    private String ownerName;
    private String city;
    private String phone;
    private Boolean active;
}
