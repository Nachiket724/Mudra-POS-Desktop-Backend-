package com.smartserve.restaurant.staff.controller;

import com.smartserve.restaurant.staff.dto.*;
import com.smartserve.restaurant.staff.service.StaffService;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;
    private final CapabilityChecker capabilityChecker;

    @GetMapping("/staff")
    public ResponseEntity<List<StaffResponseDTO>> getStaff() {
        capabilityChecker.requireCapability("PROFILE_VIEW_ALL");
        return ResponseEntity.ok(staffService.getStaff());
    }

    @PostMapping("/staff")
    public ResponseEntity<CreateStaffResponseDTO> createStaff(
            @Valid @RequestBody CreateStaffRequestDTO request) {
        return ResponseEntity.ok(staffService.createStaff(request));
    }

    @PutMapping("/staff/{id}")
    public ResponseEntity<StaffResponseDTO> updateStaff(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStaffRequestDTO request) {
        return ResponseEntity.ok(staffService.updateStaff(id, request));
    }

    @PutMapping("/staff/{id}/soft-delete")
    public ResponseEntity<Map<String, String>> softDeleteStaff(@PathVariable Long id) {
        staffService.softDeleteStaff(id);
        return ResponseEntity.ok(Map.of("message", "Staff soft-deleted successfully"));
    }

    @PutMapping("/staff/{id}/restore")
    public ResponseEntity<StaffResponseDTO> restoreStaff(@PathVariable Long id) {
        return ResponseEntity.ok(staffService.restoreStaff(id));
    }

    @PostMapping("/staff/{id}/reset-password")
    public ResponseEntity<ResetPasswordResponseDTO> resetPassword(@PathVariable Long id) {
        return ResponseEntity.ok(staffService.resetPassword(id));
    }

    @PostMapping(value = "/staff/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StaffResponseDTO> uploadPhoto(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(staffService.uploadProfilePhoto(id, file));
    }

    @GetMapping("/me")
    public ResponseEntity<StaffResponseDTO> getMyProfile() {
        capabilityChecker.requireCapability("PROFILE_VIEW_SELF");
        return ResponseEntity.ok(staffService.getMyProfile());
    }
}
