package com.smartserve.restaurant.staff.controller;

import com.smartserve.restaurant.staff.attendance.AttendanceService;
import com.smartserve.restaurant.staff.dto.AttendanceDaySummaryDTO;
import com.smartserve.restaurant.staff.dto.AttendanceSessionDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class StaffAttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/clock-in")
    public ResponseEntity<AttendanceSessionDTO> clockIn() {
        return ResponseEntity.ok(attendanceService.clockIn());
    }

    @PostMapping("/clock-out")
    public ResponseEntity<AttendanceSessionDTO> clockOut() {
        return ResponseEntity.ok(attendanceService.clockOut());
    }

    @GetMapping("/my")
    public ResponseEntity<List<AttendanceDaySummaryDTO>> getMyAttendance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(attendanceService.getMyAttendance(from, to));
    }

    @GetMapping
    public ResponseEntity<List<AttendanceDaySummaryDTO>> getAllAttendance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(attendanceService.getAllAttendance(from, to));
    }
}
