package com.smartserve.restaurant.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TableResponseDTO {

    private Long id;
    private String tableNumber;
    private String token;
    private Boolean active;
}
