package com.smartserve.restaurant.customer.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateCustomerDTO {

    @NotBlank
    private String name;

    private String phone;

    private String email;

    private String address;
}
