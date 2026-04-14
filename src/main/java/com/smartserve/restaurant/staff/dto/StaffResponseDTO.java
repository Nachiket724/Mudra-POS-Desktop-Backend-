package com.smartserve.restaurant.staff.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffResponseDTO {
    private Long id;
    private String name;
    private String email;
    private String role;
    private String phone;
    private String profileImageUrl;
    private String address;
    private LocalDate dateOfBirth;
    private String emergencyContact;
    private String idProofNumber;
    private String designation;
    private String department;
    private LocalDate joiningDate;
    private BigDecimal basicSalary;
    private Boolean active;
    private Boolean deleted;
}
