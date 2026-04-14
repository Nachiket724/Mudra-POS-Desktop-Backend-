package com.smartserve.restaurant.staff.attendance.repository;

import com.smartserve.restaurant.staff.attendance.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    Optional<AttendanceSession> findByStaffIdAndClockOutIsNull(Long staffId);

    List<AttendanceSession> findByStaffIdAndDate(Long staffId, LocalDate date);

    List<AttendanceSession> findByStaffIdAndDateBetween(Long staffId, LocalDate from, LocalDate to);
}
