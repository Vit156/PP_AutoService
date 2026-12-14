package com.autoservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreateOrderRequest(
        @NotEmpty(message = "At least one car VIN code is required")
        List<@NotBlank(message = "VIN code cannot be blank") String> carVinCodes
) {
}