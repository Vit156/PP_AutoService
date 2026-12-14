package com.autoservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignMechanicRequest(
        @NotNull(message = "Mechanic ID is required")
        @Positive(message = "Mechanic ID must be positive")
        Long mechanicId
) {
}