package com.smartserve.restaurant.staff.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreateStaffRequestDTO {

    @NotBlank
    private String name;

    @Email
    private String email;

    @NotNull
    private Long roleId;

    private String phone;
    private String address;
    private LocalDate dateOfBirth;
    private String emergencyContact;
    private String idProofNumber;
    private String designation;
    private String department;
    private BigDecimal basicSalary;
}
