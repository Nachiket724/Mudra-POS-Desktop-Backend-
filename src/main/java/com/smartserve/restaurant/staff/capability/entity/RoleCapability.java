package com.smartserve.restaurant.staff.capability.entity;

import com.smartserve.restaurant.staff.domain.entity.RoleEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "role_capabilities", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"role_id", "capability_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleCapability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private RoleEntity role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capability_id", nullable = false)
    private CapabilityEntity capability;
}
