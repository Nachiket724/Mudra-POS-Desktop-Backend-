package com.smartserve.restaurant.staff.payroll;

import com.smartserve.restaurant.entity.User;
import com.smartserve.restaurant.repository.UserRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.attendance.entity.AttendanceDaySummary;
import com.smartserve.restaurant.staff.attendance.repository.AttendanceDaySummaryRepository;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollService {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal STANDARD_HOURS_PER_DAY = new BigDecimal("8");

    private final UserRepository userRepository;
    private final AttendanceDaySummaryRepository daySummaryRepository;
    private final CapabilityChecker capabilityChecker;

    /**
     * Computes payroll for all active staff in the current user's restaurant.
     * Requires PAYROLL_MANAGE capability.
     */
    public List<PayrollDTO> calculateMonthlyPayroll(int year, int month) {
        capabilityChecker.requireCapability("PAYROLL_MANAGE");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        List<User> activeStaff = userRepository.findByRestaurantIdAndDeletedFalse(restaurantId);
        int totalWorkingDays = countWorkingDays(year, month);

        return activeStaff.stream()
                .filter(user -> user.getActive() != null && user.getActive())
                .map(user -> computePayroll(user, year, month, totalWorkingDays))
                .toList();
    }

    /**
     * Returns the current user's payroll for the given month.
     * Requires PAYROLL_VIEW_SELF capability.
     */
    public PayrollDTO getMyPayroll(int year, int month) {
        capabilityChecker.requireCapability("PAYROLL_VIEW_SELF");
        User currentUser = SecurityUtil.getCurrentUser();
        int totalWorkingDays = countWorkingDays(year, month);
        return computePayroll(currentUser, year, month, totalWorkingDays);
    }

    /**
     * Returns payroll for all staff in the restaurant.
     * Requires PAYROLL_VIEW_ALL capability.
     */
    public List<PayrollDTO> getAllPayroll(int year, int month) {
        capabilityChecker.requireCapability("PAYROLL_VIEW_ALL");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();

        List<User> activeStaff = userRepository.findByRestaurantIdAndDeletedFalse(restaurantId);
        int totalWorkingDays = countWorkingDays(year, month);

        return activeStaff.stream()
                .filter(user -> user.getActive() != null && user.getActive())
                .map(user -> computePayroll(user, year, month, totalWorkingDays))
                .toList();
    }

    private PayrollDTO computePayroll(User user, int year, int month, int totalWorkingDays) {
        BigDecimal basicSalary = user.getBasicSalary() != null
                ? user.getBasicSalary()
                : BigDecimal.ZERO;

        // Get attendance summaries for the month
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = YearMonth.of(year, month).atEndOfMonth();
        List<AttendanceDaySummary> summaries = daySummaryRepository
                .findByStaffIdAndDateBetween(user.getId(), startDate, endDate);

        // Present days: distinct dates with status != ABSENT
        int presentDays = (int) summaries.stream()
                .filter(s -> !"ABSENT".equals(s.getStatus()))
                .count();

        int absentDays = totalWorkingDays - presentDays;
        if (absentDays < 0) {
            absentDays = 0;
        }

        // Total overtime hours from summaries
        BigDecimal totalOvertimeHours = summaries.stream()
                .map(s -> s.getOvertimeHours() != null ? s.getOvertimeHours() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Payroll formula calculations using BigDecimal
        BigDecimal dailyRate = BigDecimal.ZERO;
        BigDecimal hourlyRate = BigDecimal.ZERO;
        BigDecimal absenceDeduction = BigDecimal.ZERO;
        BigDecimal overtimeBonus = BigDecimal.ZERO;
        BigDecimal netSalary = basicSalary;

        if (totalWorkingDays > 0 && basicSalary.compareTo(BigDecimal.ZERO) > 0) {
            dailyRate = basicSalary.divide(BigDecimal.valueOf(totalWorkingDays), SCALE, ROUNDING);
            hourlyRate = dailyRate.divide(STANDARD_HOURS_PER_DAY, SCALE, ROUNDING);
            absenceDeduction = dailyRate.multiply(BigDecimal.valueOf(absentDays)).setScale(SCALE, ROUNDING);
            overtimeBonus = hourlyRate.multiply(totalOvertimeHours).setScale(SCALE, ROUNDING);
            netSalary = basicSalary.subtract(absenceDeduction).add(overtimeBonus).setScale(SCALE, ROUNDING);
        }

        return PayrollDTO.builder()
                .staffId(user.getId())
                .staffName(user.getName())
                .year(year)
                .month(month)
                .basicSalary(basicSalary)
                .totalWorkingDays(totalWorkingDays)
                .presentDays(presentDays)
                .absentDays(absentDays)
                .totalOvertimeHours(totalOvertimeHours)
                .dailyRate(dailyRate)
                .hourlyRate(hourlyRate)
                .absenceDeduction(absenceDeduction)
                .overtimeBonus(overtimeBonus)
                .netSalary(netSalary)
                .build();
    }

    /**
     * Counts weekdays (Mon-Fri) in the given year/month.
     */
    int countWorkingDays(int year, int month) {
        YearMonth yearMonth = YearMonth.of(year, month);
        int daysInMonth = yearMonth.lengthOfMonth();
        int workingDays = 0;
        for (int day = 1; day <= daysInMonth; day++) {
            DayOfWeek dow = LocalDate.of(year, month, day).getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                workingDays++;
            }
        }
        return workingDays;
    }
}
