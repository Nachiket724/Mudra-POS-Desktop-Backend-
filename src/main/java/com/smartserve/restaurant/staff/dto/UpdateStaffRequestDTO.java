package com.smartserve.restaurant.staff.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class UpdateStaffRequestDTO {
    private String name;
    private String phone;
    private String address;
    private LocalDate dateOfBirth;
    private String emergencyContact;
    private String designation;
    private String department;
    private BigDecimal basicSalary;
    private Long roleId;
}
