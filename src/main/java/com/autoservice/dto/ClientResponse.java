package com.autoservice.dto;

import java.math.BigDecimal;

public record ClientResponse(
        Long id,
        String name,
        long completedRepairs,
        BigDecimal loyaltyDiscountPercentage
) {
}