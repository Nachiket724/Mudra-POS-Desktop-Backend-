package com.smartserve.restaurant.staff.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRoleCapabilitiesRequestDTO {

    @NotNull(message = "Capability IDs are required")
    private Set<Long> capabilityIds;
}
