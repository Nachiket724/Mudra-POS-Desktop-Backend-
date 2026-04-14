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
public class AttendanceDaySummaryDTO {
    private Long id;
    private Long staffId;
    private String staffName;
    private LocalDate date;
    private BigDecimal totalHours;
    private BigDecimal overtimeHours;
    private Integer sessionCount;
    private String status;
}
