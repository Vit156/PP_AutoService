package com.autoservice.dto;

import com.autoservice.domain.Specialization;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateMechanicRequest(
        @NotBlank(message = "Mechanic name is required")
        @Size(max = 255, message = "Mechanic name must not exceed 255 characters")
        String name,

        @NotEmpty(message = "At least one specialization is required")
        List<@NotNull(message = "Specialization cannot be null") Specialization> specializations
) {
}