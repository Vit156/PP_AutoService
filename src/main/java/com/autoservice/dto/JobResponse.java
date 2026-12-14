package com.autoservice.dto;

import com.autoservice.domain.JobStatus;
import com.autoservice.domain.Specialization;
import java.math.BigDecimal;

public record JobResponse(
        Long id,
        String name,
        JobStatus status,
        Specialization specialization,
        BigDecimal workCost,
        BigDecimal partsCost,
        BigDecimal totalCost
) {
}