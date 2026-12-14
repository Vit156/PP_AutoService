package com.autoservice.mapper;

import com.autoservice.domain.Mechanic;
import com.autoservice.dto.MechanicResponse;
import org.springframework.stereotype.Component;

@Component
public class MechanicMapper {

    public MechanicResponse toResponse(Mechanic mechanic) {
        return new MechanicResponse(
                mechanic.getId(),
                mechanic.getName(),
                mechanic.getSpecialization(),
                mechanic.isAvailable()
        );
    }
}