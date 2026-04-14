package com.smartserve.restaurant.staff.attendance.repository;

import com.smartserve.restaurant.staff.attendance.entity.AttendanceDaySummary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceDaySummaryRepository extends JpaRepository<AttendanceDaySummary, Long> {

    List<AttendanceDaySummary> findByStaffIdAndDateBetween(Long staffId, LocalDate from, LocalDate to);

    List<AttendanceDaySummary> findByRestaurantIdAndDateBetween(Long restaurantId, LocalDate from, LocalDate to);

    Optional<AttendanceDaySummary> findByStaffIdAndDate(Long staffId, LocalDate date);
}
