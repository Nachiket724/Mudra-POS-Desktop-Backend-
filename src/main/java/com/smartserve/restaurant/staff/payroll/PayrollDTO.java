package com.smartserve.restaurant.staff.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollDTO {
    private Long staffId;
    private String staffName;
    private int year;
    private int month;
    private BigDecimal basicSalary;
    private int totalWorkingDays;
    private int presentDays;
    private int absentDays;
    private BigDecimal totalOvertimeHours;
    private BigDecimal dailyRate;
    private BigDecimal hourlyRate;
    private BigDecimal absenceDeduction;
    private BigDecimal overtimeBonus;
    private BigDecimal netSalary;
}
