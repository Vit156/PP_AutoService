package com.autoservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateCarRequest(
        @NotBlank(message = "VIN code is required")
        @Size(max = 50, message = "VIN code must not exceed 50 characters")
        String vinCode,

        @NotBlank(message = "Car model is required")
        @Size(max = 100, message = "Car model must not exceed 100 characters")
        String model,

        @NotBlank(message = "Car brand is required")
        @Size(max = 100, message = "Car brand must not exceed 100 characters")
        String brand,

        @NotNull(message = "Release year is required")
        @Min(value = 1886, message = "Release year must be at least 1886")
        Integer year,

        @NotNull(message = "Owner ID is required")
        @Positive(message = "Owner ID must be positive")
        Long ownerId,

        @Size(max = 255, message = "Company name must not exceed 255 characters")
        String companyName
) {
}