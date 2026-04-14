package com.smartserve.restaurant.staff.attendance;

import com.smartserve.restaurant.common.audit.AuditLogService;
import com.smartserve.restaurant.entity.User;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.attendance.entity.AttendanceDaySummary;
import com.smartserve.restaurant.staff.attendance.entity.AttendanceSession;
import com.smartserve.restaurant.staff.attendance.repository.AttendanceDaySummaryRepository;
import com.smartserve.restaurant.staff.attendance.repository.AttendanceSessionRepository;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import com.smartserve.restaurant.staff.dto.AttendanceDaySummaryDTO;
import com.smartserve.restaurant.staff.dto.AttendanceSessionDTO;
import com.smartserve.restaurant.staff.exception.IllegalOperationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceService {

    private static final BigDecimal STANDARD_HOURS = new BigDecimal("8");
    private static final BigDecimal HALF_DAY_THRESHOLD = new BigDecimal("4");

    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceDaySummaryRepository daySummaryRepository;
    private final CapabilityChecker capabilityChecker;
    private final AuditLogService auditLogService;

    @Transactional
    public AttendanceSessionDTO clockIn() {
        capabilityChecker.requireCapability("ATTENDANCE_SELF");
        User staff = SecurityUtil.getCurrentUser();
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // Reject if there's an open session
        sessionRepository.findByStaffIdAndClockOutIsNull(staff.getId())
                .ifPresent(s -> {
                    throw new IllegalOperationException(
                            "Cannot clock in: an open session already exists. Please clock out first.");
                });

        AttendanceSession session = AttendanceSession.builder()
                .staff(staff)
                .restaurant(staff.getRestaurant())
                .date(today)
                .clockIn(now)
                .build();
        sessionRepository.save(session);

        auditLogService.log("ATTENDANCE_CLOCK_IN", "AttendanceSession", session.getId(),
                staff.getId(), null, null);

        log.info("Clock-in recorded: staffId={}, sessionId={}, date={}", staff.getId(), session.getId(), today);
        return toSessionDTO(session);
    }

    @Transactional
    public AttendanceSessionDTO clockOut() {
        capabilityChecker.requireCapability("ATTENDANCE_SELF");
        User staff = SecurityUtil.getCurrentUser();

        AttendanceSession session = sessionRepository.findByStaffIdAndClockOutIsNull(staff.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No open attendance session found"));

        LocalDateTime now = LocalDateTime.now();
        session.setClockOut(now);

        // Compute session duration in hours
        Duration duration = Duration.between(session.getClockIn(), now);
        BigDecimal hours = BigDecimal.valueOf(duration.toMinutes())
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        session.setSessionHours(hours);
        sessionRepository.save(session);

        // Update day summary
        computeDaySummary(staff.getId(), session.getDate());

        auditLogService.log("ATTENDANCE_CLOCK_OUT", "AttendanceSession", session.getId(),
                staff.getId(), null, null);

        log.info("Clock-out recorded: staffId={}, sessionId={}, hours={}", staff.getId(), session.getId(), hours);
        return toSessionDTO(session);
    }

    @Transactional
    public AttendanceDaySummary computeDaySummary(Long staffId, LocalDate date) {
        List<AttendanceSession> sessions = sessionRepository.findByStaffIdAndDate(staffId, date);

        BigDecimal totalHours = sessions.stream()
                .filter(s -> s.getSessionHours() != null)
                .map(AttendanceSession::getSessionHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal overtimeHours = totalHours.subtract(STANDARD_HOURS).max(BigDecimal.ZERO);
        int sessionCount = sessions.size();
        String status = computeStatus(totalHours);

        AttendanceDaySummary summary = daySummaryRepository.findByStaffIdAndDate(staffId, date)
                .orElseGet(() -> {
                    // Need to look up the user for restaurant info
                    User staff = sessions.isEmpty() ? null : sessions.get(0).getStaff();
                    return AttendanceDaySummary.builder()
                            .staff(staff)
                            .restaurant(staff != null ? staff.getRestaurant() : null)
                            .date(date)
                            .build();
                });

        summary.setTotalHours(totalHours);
        summary.setOvertimeHours(overtimeHours);
        summary.setSessionCount(sessionCount);
        summary.setStatus(status);

        return daySummaryRepository.save(summary);
    }

    public List<AttendanceDaySummaryDTO> getMyAttendance(LocalDate from, LocalDate to) {
        capabilityChecker.requireCapability("ATTENDANCE_SELF");
        User staff = SecurityUtil.getCurrentUser();
        return daySummaryRepository.findByStaffIdAndDateBetween(staff.getId(), from, to)
                .stream()
                .map(this::toSummaryDTO)
                .toList();
    }

    public List<AttendanceDaySummaryDTO> getAllAttendance(LocalDate from, LocalDate to) {
        capabilityChecker.requireCapability("ATTENDANCE_VIEW_ALL");
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return daySummaryRepository.findByRestaurantIdAndDateBetween(restaurantId, from, to)
                .stream()
                .map(this::toSummaryDTO)
                .toList();
    }

    private String computeStatus(BigDecimal totalHours) {
        if (totalHours.compareTo(BigDecimal.ZERO) == 0) {
            return "ABSENT";
        } else if (totalHours.compareTo(HALF_DAY_THRESHOLD) < 0) {
            return "HALF_DAY";
        } else if (totalHours.compareTo(STANDARD_HOURS) > 0) {
            return "OVERTIME";
        } else {
            return "PRESENT";
        }
    }

    private AttendanceSessionDTO toSessionDTO(AttendanceSession s) {
        return AttendanceSessionDTO.builder()
                .id(s.getId())
                .staffId(s.getStaff().getId())
                .staffName(s.getStaff().getName())
                .date(s.getDate())
                .clockIn(s.getClockIn())
                .clockOut(s.getClockOut())
                .sessionHours(s.getSessionHours())
                .build();
    }

    private AttendanceDaySummaryDTO toSummaryDTO(AttendanceDaySummary s) {
        return AttendanceDaySummaryDTO.builder()
                .id(s.getId())
                .staffId(s.getStaff().getId())
                .staffName(s.getStaff().getName())
                .date(s.getDate())
                .totalHours(s.getTotalHours())
                .overtimeHours(s.getOvertimeHours())
                .sessionCount(s.getSessionCount())
                .status(s.getStatus())
                .build();
    }
}
