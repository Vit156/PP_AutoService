package com.autoservice.dto;

import com.autoservice.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        OrderStatus status,
        List<CarResponse> cars,
        MechanicResponse assignedMechanic,
        List<JobResponse> jobs,
        BigDecimal baseCost,
        BigDecimal finalPrice,
        LocalDateTime completedAt,
        Long version
) {
}