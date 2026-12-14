package com.autoservice.controller;

import com.autoservice.domain.Mechanic;
import com.autoservice.dto.CreateMechanicRequest;
import com.autoservice.dto.MechanicResponse;
import com.autoservice.mapper.MechanicMapper;
import com.autoservice.service.MechanicService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/mechanics")
@RequiredArgsConstructor
public class MechanicController {

    private final MechanicService mechanicService;
    private final MechanicMapper mechanicMapper;

    @PostMapping
    public ResponseEntity<MechanicResponse> registerMechanic(@Valid @RequestBody CreateMechanicRequest request) {
        Mechanic created = mechanicService.registerMechanic(request.name(), request.specializations());
        MechanicResponse response = mechanicMapper.toResponse(created);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MechanicResponse> getMechanicById(@PathVariable Long id) {
        return ResponseEntity.ok(mechanicMapper.toResponse(mechanicService.getMechanicById(id)));
    }

    @GetMapping
    public ResponseEntity<List<MechanicResponse>> getAllMechanics() {
        List<MechanicResponse> mechanics = mechanicService.getAllMechanics().stream()
                .map(mechanicMapper::toResponse)
                .toList();
        return ResponseEntity.ok(mechanics);
    }
}