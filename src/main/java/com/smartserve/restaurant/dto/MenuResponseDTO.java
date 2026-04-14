package com.smartserve.restaurant.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MenuResponseDTO {

    private Long id;
    private String name;
    private Boolean active;
}
