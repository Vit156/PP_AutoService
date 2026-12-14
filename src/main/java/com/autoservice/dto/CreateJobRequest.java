package com.autoservice.dto;

import com.autoservice.domain.Specialization;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateJobRequest(
        @NotBlank(message = "Job name is required")
        @Size(max = 255, message = "Job name must not exceed 255 characters")
        String name,

        @NotNull(message = "Specialization is required")
        Specialization specialization,

        @NotNull(message = "Work cost is required")
        @PositiveOrZero(message = "Work cost must be zero or positive")
        BigDecimal workCost,

        @NotNull(message = "Parts cost is required")
        @PositiveOrZero(message = "Parts cost must be zero or positive")
        BigDecimal partsCost
) {
}