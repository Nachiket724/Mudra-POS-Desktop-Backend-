package com.smartserve.restaurant.staff.payroll;

import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.entity.User;
import com.smartserve.restaurant.repository.UserRepository;
import com.smartserve.restaurant.staff.attendance.entity.AttendanceDaySummary;
import com.smartserve.restaurant.staff.attendance.repository.AttendanceDaySummaryRepository;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import com.smartserve.restaurant.security.SecurityUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayrollServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AttendanceDaySummaryRepository daySummaryRepository;

    @Mock
    private CapabilityChecker capabilityChecker;

    @InjectMocks
    private PayrollService payrollService;

    private Restaurant restaurant;
    private User staffUser;
    private RoleEntity waiterRole;

    @BeforeEach
    void setUp() {
        restaurant = Restaurant.builder().id(1L).name("Test Restaurant").build();
        waiterRole = RoleEntity.builder().id(2L).name("WAITER").restaurant(restaurant).systemRole(true).build();
        staffUser = User.builder()
                .id(10L)
                .name("John Doe")
                .email("john@test.com")
                .restaurant(restaurant)
                .roleEntity(waiterRole)
                .basicSalary(new BigDecimal("30000.00"))
                .active(true)
                .deleted(false)
                .build();
    }

    @Test
    void countWorkingDays_january2024() {
        // January 2024 has 23 weekdays
        int days = payrollService.countWorkingDays(2024, 1);
        assertEquals(23, days);
    }

    @Test
    void countWorkingDays_february2024_leapYear() {
        // February 2024 (leap year) has 21 weekdays
        int days = payrollService.countWorkingDays(2024, 2);
        assertEquals(21, days);
    }

    @Test
    void getMyPayroll_computesCorrectPayroll() {
        try (MockedStatic<SecurityUtil> secUtil = mockStatic(SecurityUtil.class)) {
            secUtil.when(SecurityUtil::getCurrentUser).thenReturn(staffUser);
            secUtil.when(SecurityUtil::getCurrentRestaurantId).thenReturn(1L);

            // Staff was present 20 out of 23 working days, with 5 hours overtime total
            AttendanceDaySummary presentDay = AttendanceDaySummary.builder()
                    .staff(staffUser).restaurant(restaurant)
                    .totalHours(new BigDecimal("8.00"))
                    .overtimeHours(BigDecimal.ZERO)
                    .status("PRESENT").build();

            AttendanceDaySummary overtimeDay = AttendanceDaySummary.builder()
                    .staff(staffUser).restaurant(restaurant)
                    .totalHours(new BigDecimal("10.50"))
                    .overtimeHours(new BigDecimal("2.50"))
                    .status("OVERTIME").build();

            // 18 normal present days + 2 overtime days = 20 present days
            List<AttendanceDaySummary> summaries = new java.util.ArrayList<>();
            for (int i = 0; i < 18; i++) summaries.add(presentDay);
            summaries.add(overtimeDay);
            summaries.add(overtimeDay);

            when(daySummaryRepository.findByStaffIdAndDateBetween(eq(10L), any(), any()))
                    .thenReturn(summaries);

            // January 2024 has 23 working days
            PayrollDTO result = payrollService.getMyPayroll(2024, 1);

            assertEquals(10L, result.getStaffId());
            assertEquals("John Doe", result.getStaffName());
            assertEquals(2024, result.getYear());
            assertEquals(1, result.getMonth());
            assertEquals(new BigDecimal("30000.00"), result.getBasicSalary());
            assertEquals(23, result.getTotalWorkingDays());
            assertEquals(20, result.getPresentDays());
            assertEquals(3, result.getAbsentDays());

            // dailyRate = 30000 / 23 = 1304.35
            BigDecimal expectedDailyRate = new BigDecimal("30000.00")
                    .divide(BigDecimal.valueOf(23), 2, RoundingMode.HALF_UP);
            assertEquals(expectedDailyRate, result.getDailyRate());

            // hourlyRate = 1304.35 / 8 = 163.04
            BigDecimal expectedHourlyRate = expectedDailyRate
                    .divide(new BigDecimal("8"), 2, RoundingMode.HALF_UP);
            assertEquals(expectedHourlyRate, result.getHourlyRate());

            // absenceDeduction = 1304.35 * 3 = 3913.05
            BigDecimal expectedAbsenceDeduction = expectedDailyRate
                    .multiply(BigDecimal.valueOf(3)).setScale(2, RoundingMode.HALF_UP);
            assertEquals(expectedAbsenceDeduction, result.getAbsenceDeduction());

            // totalOvertimeHours = 2.50 + 2.50 = 5.00
            assertEquals(new BigDecimal("5.00"), result.getTotalOvertimeHours());

            // overtimeBonus = 163.04 * 5.00 = 815.20
            BigDecimal expectedOvertimeBonus = expectedHourlyRate
                    .multiply(new BigDecimal("5.00")).setScale(2, RoundingMode.HALF_UP);
            assertEquals(expectedOvertimeBonus, result.getOvertimeBonus());

            // netSalary = 30000 - 3913.05 + 815.20 = 26902.15
            BigDecimal expectedNet = new BigDecimal("30000.00")
                    .subtract(expectedAbsenceDeduction)
                    .add(expectedOvertimeBonus)
                    .setScale(2, RoundingMode.HALF_UP);
            assertEquals(expectedNet, result.getNetSalary());
        }
    }

    @Test
    void getMyPayroll_zeroSalary_returnsZeroPayroll() {
        try (MockedStatic<SecurityUtil> secUtil = mockStatic(SecurityUtil.class)) {
            User zeroSalaryUser = User.builder()
                    .id(11L).name("Zero Sal").email("zero@test.com")
                    .restaurant(restaurant).roleEntity(waiterRole)
                    .basicSalary(BigDecimal.ZERO).active(true).deleted(false).build();

            secUtil.when(SecurityUtil::getCurrentUser).thenReturn(zeroSalaryUser);
            secUtil.when(SecurityUtil::getCurrentRestaurantId).thenReturn(1L);

            when(daySummaryRepository.findByStaffIdAndDateBetween(eq(11L), any(), any()))
                    .thenReturn(List.of());

            PayrollDTO result = payrollService.getMyPayroll(2024, 1);

            assertEquals(BigDecimal.ZERO, result.getBasicSalary());
            assertEquals(BigDecimal.ZERO, result.getDailyRate());
            assertEquals(BigDecimal.ZERO, result.getHourlyRate());
            assertEquals(BigDecimal.ZERO, result.getAbsenceDeduction());
            assertEquals(BigDecimal.ZERO, result.getOvertimeBonus());
            assertEquals(BigDecimal.ZERO, result.getNetSalary());
        }
    }

    @Test
    void getMyPayroll_nullSalary_treatedAsZero() {
        try (MockedStatic<SecurityUtil> secUtil = mockStatic(SecurityUtil.class)) {
            User nullSalaryUser = User.builder()
                    .id(12L).name("Null Sal").email("null@test.com")
                    .restaurant(restaurant).roleEntity(waiterRole)
                    .basicSalary(null).active(true).deleted(false).build();

            secUtil.when(SecurityUtil::getCurrentUser).thenReturn(nullSalaryUser);
            secUtil.when(SecurityUtil::getCurrentRestaurantId).thenReturn(1L);

            when(daySummaryRepository.findByStaffIdAndDateBetween(eq(12L), any(), any()))
                    .thenReturn(List.of());

            PayrollDTO result = payrollService.getMyPayroll(2024, 1);

            assertEquals(BigDecimal.ZERO, result.getBasicSalary());
            assertEquals(BigDecimal.ZERO, result.getNetSalary());
        }
    }

    @Test
    void calculateMonthlyPayroll_filtersActiveStaffOnly() {
        try (MockedStatic<SecurityUtil> secUtil = mockStatic(SecurityUtil.class)) {
            secUtil.when(SecurityUtil::getCurrentRestaurantId).thenReturn(1L);

            User inactiveUser = User.builder()
                    .id(20L).name("Inactive").email("inactive@test.com")
                    .restaurant(restaurant).roleEntity(waiterRole)
                    .basicSalary(new BigDecimal("20000.00"))
                    .active(false).deleted(false).build();

            when(userRepository.findByRestaurantIdAndDeletedFalse(1L))
                    .thenReturn(List.of(staffUser, inactiveUser));
            when(daySummaryRepository.findByStaffIdAndDateBetween(eq(10L), any(), any()))
                    .thenReturn(List.of());

            List<PayrollDTO> results = payrollService.calculateMonthlyPayroll(2024, 1);

            // Only active staff should be included
            assertEquals(1, results.size());
            assertEquals("John Doe", results.get(0).getStaffName());
        }
    }

    @Test
    void getAllPayroll_requiresPayrollViewAll() {
        try (MockedStatic<SecurityUtil> secUtil = mockStatic(SecurityUtil.class)) {
            secUtil.when(SecurityUtil::getCurrentRestaurantId).thenReturn(1L);

            when(userRepository.findByRestaurantIdAndDeletedFalse(1L))
                    .thenReturn(List.of(staffUser));
            when(daySummaryRepository.findByStaffIdAndDateBetween(eq(10L), any(), any()))
                    .thenReturn(List.of());

            payrollService.getAllPayroll(2024, 1);

            verify(capabilityChecker).requireCapability("PAYROLL_VIEW_ALL");
        }
    }

    @Test
    void getMyPayroll_fullAttendance_noDeductions() {
        try (MockedStatic<SecurityUtil> secUtil = mockStatic(SecurityUtil.class)) {
            secUtil.when(SecurityUtil::getCurrentUser).thenReturn(staffUser);
            secUtil.when(SecurityUtil::getCurrentRestaurantId).thenReturn(1L);

            // All 23 working days present, no overtime
            List<AttendanceDaySummary> summaries = new java.util.ArrayList<>();
            for (int i = 0; i < 23; i++) {
                summaries.add(AttendanceDaySummary.builder()
                        .staff(staffUser).restaurant(restaurant)
                        .totalHours(new BigDecimal("8.00"))
                        .overtimeHours(BigDecimal.ZERO)
                        .status("PRESENT").build());
            }

            when(daySummaryRepository.findByStaffIdAndDateBetween(eq(10L), any(), any()))
                    .thenReturn(summaries);

            PayrollDTO result = payrollService.getMyPayroll(2024, 1);

            assertEquals(23, result.getPresentDays());
            assertEquals(0, result.getAbsentDays());
            assertEquals(0, result.getAbsenceDeduction().compareTo(BigDecimal.ZERO));
            assertEquals(0, result.getOvertimeBonus().compareTo(BigDecimal.ZERO));
            assertEquals(0, result.getNetSalary().compareTo(new BigDecimal("30000.00")));
        }
    }
}
