package com.autoservice.dto;

public record CarResponse(
        String vinCode,
        String carType,
        String model,
        String brand,
        int year,
        Long ownerId,
        String ownerName,
        String companyName
) {
}