package com.smartserve.restaurant.staff.service;

import com.smartserve.restaurant.common.audit.AuditLogService;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import com.smartserve.restaurant.staff.dto.*;
import com.smartserve.restaurant.staff.exception.IllegalOperationException;
import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.entity.User;
import com.smartserve.restaurant.exception.DuplicateEmailException;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.repository.UserRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import com.smartserve.restaurant.staff.domain.repository.RoleEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StaffService {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final RoleEntityRepository roleEntityRepository;
    private final CapabilityChecker capabilityChecker;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String PASSWORD_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%&*";
    private static final String OWNER_ROLE = "OWNER";

    public List<StaffResponseDTO> getStaff() {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return userRepository.findByRestaurantIdAndDeletedFalse(restaurantId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public StaffResponseDTO getMyProfile() {
        User user = SecurityUtil.getCurrentUser();
        return toDTO(user);
    }

    @Transactional
    public CreateStaffResponseDTO createStaff(CreateStaffRequestDTO dto) {
        capabilityChecker.requireCapability("STAFF_CREATE");

        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateEmailException("Staff already exists with email: " + dto.getEmail());
        }

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        RoleEntity role = roleEntityRepository.findById(dto.getRoleId())
                .filter(r -> r.getRestaurant().getId().equals(restaurantId))
                .orElseThrow(() -> new ResourceNotFoundException("Role not found for this restaurant"));

        String temporaryPassword = generateSecurePassword(12);

        User staff = User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(temporaryPassword))
                .roleEntity(role)
                .restaurant(restaurant)
                .mustChangePassword(true)
                .phone(dto.getPhone())
                .address(dto.getAddress())
                .dateOfBirth(dto.getDateOfBirth())
                .emergencyContact(dto.getEmergencyContact())
                .idProofNumber(dto.getIdProofNumber())
                .designation(dto.getDesignation())
                .department(dto.getDepartment())
                .basicSalary(dto.getBasicSalary())
                .joiningDate(LocalDate.now())
                .active(true)
                .deleted(false)
                .build();
        userRepository.save(staff);

        auditLogService.logWithObjects("STAFF_CREATED", "USER", staff.getId(),
                staff.getId(), null, buildSafeUserMap(staff));

        log.info("Staff created: email={}, restaurantId={}", staff.getEmail(), restaurantId);

        return CreateStaffResponseDTO.builder()
                .name(staff.getName())
                .email(staff.getEmail())
                .temporaryPassword(temporaryPassword)
                .build();
    }

    @Transactional
    public StaffResponseDTO updateStaff(Long staffId, UpdateStaffRequestDTO dto) {
        capabilityChecker.requireCapability("STAFF_UPDATE");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        User staff = userRepository.findByIdAndRestaurantIdAndDeletedFalse(staffId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found in your restaurant"));

        BigDecimal oldSalary = staff.getBasicSalary();

        if (dto.getName() != null) staff.setName(dto.getName());
        if (dto.getPhone() != null) staff.setPhone(dto.getPhone());
        if (dto.getAddress() != null) staff.setAddress(dto.getAddress());
        if (dto.getDateOfBirth() != null) staff.setDateOfBirth(dto.getDateOfBirth());
        if (dto.getEmergencyContact() != null) staff.setEmergencyContact(dto.getEmergencyContact());
        if (dto.getDesignation() != null) staff.setDesignation(dto.getDesignation());
        if (dto.getDepartment() != null) staff.setDepartment(dto.getDepartment());
        if (dto.getBasicSalary() != null) staff.setBasicSalary(dto.getBasicSalary());

        if (dto.getRoleId() != null) {
            RoleEntity role = roleEntityRepository.findById(dto.getRoleId())
                    .filter(r -> r.getRestaurant().getId().equals(restaurantId))
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found for this restaurant"));
            staff.setRoleEntity(role);
        }

        userRepository.save(staff);

        if (dto.getBasicSalary() != null && !dto.getBasicSalary().equals(oldSalary)) {
            Map<String, Object> before = Map.of("basicSalary", oldSalary != null ? oldSalary : "null");
            Map<String, Object> after = Map.of("basicSalary", dto.getBasicSalary());
            auditLogService.logWithObjects("SALARY_UPDATED", "USER", staffId,
                    staffId, before, after);
        }

        log.info("Staff updated: staffId={}, restaurantId={}", staffId, restaurantId);
        return toDTO(staff);
    }

    @Transactional
    public void softDeleteStaff(Long staffId) {
        capabilityChecker.requireCapability("STAFF_SOFT_DELETE");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        User staff = userRepository.findByIdAndRestaurantIdAndDeletedFalse(staffId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found in your restaurant"));

        if (staff.getRoleEntity() != null && OWNER_ROLE.equals(staff.getRoleEntity().getName())) {
            throw new IllegalOperationException("Cannot soft-delete an OWNER account");
        }

        staff.setDeleted(true);
        userRepository.save(staff);

        auditLogService.log("STAFF_DELETED", "USER", staffId, staffId, null, null);

        log.info("Staff soft-deleted: staffId={}, restaurantId={}", staffId, restaurantId);
    }

    @Transactional
    public StaffResponseDTO restoreStaff(Long staffId) {
        capabilityChecker.requireCapability("STAFF_RESTORE");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        User staff = userRepository.findByIdAndRestaurantId(staffId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found in your restaurant"));

        staff.setDeleted(false);
        userRepository.save(staff);
        log.info("Staff restored: staffId={}, restaurantId={}", staffId, restaurantId);
        return toDTO(staff);
    }

    @Transactional
    public ResetPasswordResponseDTO resetPassword(Long staffId) {
        capabilityChecker.requireCapability("STAFF_RESET_PASSWORD");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        User staff = userRepository.findByIdAndRestaurantIdAndDeletedFalse(staffId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found in your restaurant"));

        String temporaryPassword = generateSecurePassword(12);
        staff.setPassword(passwordEncoder.encode(temporaryPassword));
        staff.setMustChangePassword(true);
        userRepository.save(staff);

        auditLogService.log("PASSWORD_RESET", "USER", staffId, staffId, null, null);

        log.info("Password reset for staff: staffId={}, restaurantId={}", staffId, restaurantId);
        return ResetPasswordResponseDTO.builder()
                .staffId(staffId)
                .temporaryPassword(temporaryPassword)
                .build();
    }

    @Transactional
    public StaffResponseDTO uploadProfilePhoto(Long staffId, MultipartFile file) {
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        User staff = userRepository.findByIdAndRestaurantIdAndDeletedFalse(staffId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found in your restaurant"));

        try {
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);

            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String storedFilename = UUID.randomUUID() + extension;

            Path filePath = uploadPath.resolve(storedFilename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            String fileUrl = "/uploads/" + storedFilename;
            staff.setProfileImageUrl(fileUrl);
            userRepository.save(staff);

            log.info("Profile photo uploaded: staffId={}, file={}", staffId, storedFilename);
            return toDTO(staff);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store profile photo", e);
        }
    }

    private StaffResponseDTO toDTO(User user) {
        String roleName = user.getRoleEntity() != null ? user.getRoleEntity().getName() : "UNKNOWN";
        return StaffResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(roleName)
                .phone(user.getPhone())
                .profileImageUrl(user.getProfileImageUrl())
                .address(user.getAddress())
                .dateOfBirth(user.getDateOfBirth())
                .emergencyContact(user.getEmergencyContact())
                .idProofNumber(user.getIdProofNumber())
                .designation(user.getDesignation())
                .department(user.getDepartment())
                .joiningDate(user.getJoiningDate())
                .basicSalary(user.getBasicSalary())
                .active(user.getActive())
                .deleted(user.getDeleted())
                .build();
    }

    private String generateSecurePassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(PASSWORD_CHARS.charAt(SECURE_RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }

    /**
     * Build a map of user fields safe for audit logging — never includes password or password hash.
     */
    private Map<String, Object> buildSafeUserMap(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("name", user.getName());
        map.put("email", user.getEmail());
        map.put("role", user.getRoleEntity() != null ? user.getRoleEntity().getName() : null);
        map.put("phone", user.getPhone());
        map.put("designation", user.getDesignation());
        map.put("department", user.getDepartment());
        map.put("basicSalary", user.getBasicSalary());
        map.put("joiningDate", user.getJoiningDate());
        map.put("active", user.getActive());
        return map;
    }
}
