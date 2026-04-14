package com.smartserve.restaurant.staff.payroll;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService payrollService;

    @PostMapping("/calculate")
    public ResponseEntity<List<PayrollDTO>> calculatePayroll(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(payrollService.calculateMonthlyPayroll(year, month));
    }

    @GetMapping("/me")
    public ResponseEntity<PayrollDTO> getMyPayroll(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(payrollService.getMyPayroll(year, month));
    }

    @GetMapping
    public ResponseEntity<List<PayrollDTO>> getAllPayroll(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(payrollService.getAllPayroll(year, month));
    }
}
