package com.autoservice.dto;

import com.autoservice.domain.Specialization;
import java.util.List;

public record MechanicResponse(
        Long id,
        String name,
        List<Specialization> specializations,
        boolean available
) {
}