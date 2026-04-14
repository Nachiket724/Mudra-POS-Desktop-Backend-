package com.smartserve.restaurant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MenuRequestDTO {

    @NotBlank(message = "Menu name is required")
    private String name;

    @NotNull(message = "Active status is required")
    private Boolean active;
}
