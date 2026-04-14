package com.smartserve.restaurant.entity;

import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_restaurant_id", columnList = "restaurant_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    @Column(unique = true)
    private String email;

    private String password;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id")
    private RoleEntity roleEntity;

    @ManyToOne
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;

    @Column(nullable = false, columnDefinition = "boolean default false")
    @Builder.Default
    private Boolean mustChangePassword = false;

    // --- Staff profile fields ---

    private String profileImageUrl;

    private String phone;

    private String address;

    private LocalDate dateOfBirth;

    private String emergencyContact;

    private String idProofNumber;

    private String designation;

    private String department;

    private LocalDate joiningDate;

    @Column(precision = 10, scale = 2)
    private BigDecimal basicSalary;

    @Column(nullable = false, columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean active = true;

    @Column(nullable = false, columnDefinition = "boolean default false")
    @Builder.Default
    private Boolean deleted = false;
}
