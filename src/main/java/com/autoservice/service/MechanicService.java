package com.autoservice.service;

import com.autoservice.domain.Mechanic;
import com.autoservice.domain.Specialization;
import com.autoservice.exception.ResourceNotFoundException;
import com.autoservice.repository.MechanicRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MechanicService {

    private final MechanicRepository mechanicRepository;

    @Transactional
    public Mechanic registerMechanic(String name, List<Specialization> specializations) {
        Mechanic mechanic = new Mechanic(name, specializations);
        return mechanicRepository.save(mechanic);
    }

    @Transactional(readOnly = true)
    public Mechanic getMechanicById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Mechanic ID cannot be null");
        }
        return mechanicRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Mechanic> getAllMechanics() {
        return mechanicRepository.findAll();
    }
}