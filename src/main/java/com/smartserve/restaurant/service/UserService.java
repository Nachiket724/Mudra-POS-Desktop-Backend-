package com.smartserve.restaurant.service;

import com.smartserve.restaurant.dto.*;
import com.smartserve.restaurant.entity.Restaurant;
import com.smartserve.restaurant.entity.User;
import com.smartserve.restaurant.exception.DuplicateEmailException;
import com.smartserve.restaurant.exception.InvalidCredentialsException;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.repository.UserRepository;
import com.smartserve.restaurant.security.JwtUtil;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.DataSeeder;
import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import com.smartserve.restaurant.staff.domain.repository.RoleEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final RoleEntityRepository roleEntityRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final DataSeeder dataSeeder;

    @Transactional
    public RegisterResponseDTO register(RegisterRequestDTO registerRequestDTO) {
        if (userRepository.existsByEmail(registerRequestDTO.getEmail())) {
            log.warn("Registration failed: duplicate email {}", registerRequestDTO.getEmail());
            throw new DuplicateEmailException("User already exists with email: " + registerRequestDTO.getEmail());
        }

        Restaurant restaurant = Restaurant.builder()
                .name(registerRequestDTO.getRestaurantName())
                .ownerName(registerRequestDTO.getName())
                .city(registerRequestDTO.getCity())
                .phone(registerRequestDTO.getPhone())
                .active(true)
                .build();
        Restaurant savedRestaurant = restaurantRepository.save(restaurant);

        // Seed all default roles and capabilities for this restaurant
        dataSeeder.seedDefaultRolesForRestaurant(savedRestaurant);

        // Look up the seeded OWNER role
        RoleEntity ownerRole = roleEntityRepository.findByNameAndRestaurantId("OWNER", savedRestaurant.getId())
                .orElseThrow(() -> new ResourceNotFoundException("OWNER role not found after seeding"));

        User user = User.builder()
                .name(registerRequestDTO.getName())
                .email(registerRequestDTO.getEmail())
                .password(passwordEncoder.encode(registerRequestDTO.getPassword()))
                .roleEntity(ownerRole)
                .restaurant(savedRestaurant)
                .mustChangePassword(false)
                .active(true)
                .build();
        User savedUser = userRepository.save(user);

        String token = jwtUtil.generateToken(savedUser);
        log.info("Registration successful: email={}, restaurant={}", savedUser.getEmail(), savedRestaurant.getName());

        String roleName = savedUser.getRoleEntity() != null ? savedUser.getRoleEntity().getName() : "OWNER";
        return RegisterResponseDTO.builder()
                .token(token)
                .name(savedUser.getName())
                .email(savedUser.getEmail())
                .role(roleName)
                .restaurantName(savedRestaurant.getName())
                .restaurantId(savedRestaurant.getId())
                .build();
    }

    public LoginResponseDTO login(LoginRequestDTO loginRequestDTO) {
        User user = userRepository.findByEmail(loginRequestDTO.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login failed: email not found {}", loginRequestDTO.getEmail());
                    return new InvalidCredentialsException("Invalid credentials");
                });

        if (!passwordEncoder.matches(loginRequestDTO.getPassword(), user.getPassword())) {
            log.warn("Login failed: wrong password for {}", loginRequestDTO.getEmail());
            throw new InvalidCredentialsException("Invalid credentials");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            log.warn("Login failed: deactivated account {}", loginRequestDTO.getEmail());
            throw new InvalidCredentialsException("Account is deactivated. Contact your restaurant owner.");
        }

        String token = jwtUtil.generateToken(user);
        log.info("Login successful: email={}", user.getEmail());

        return LoginResponseDTO.builder()
                .token(token)
                .mustChangePassword(user.getMustChangePassword())
                .build();
    }

    @Transactional
    public void changePassword(ChangePasswordRequestDTO request) {
        User user = SecurityUtil.getCurrentUser();

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            log.warn("Password change failed: wrong old password for {}", user.getEmail());
            throw new InvalidCredentialsException("Old password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);

        log.info("Password changed: email={}", user.getEmail());
    }
}
