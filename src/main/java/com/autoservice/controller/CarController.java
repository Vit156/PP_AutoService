package com.autoservice.controller;

import com.autoservice.domain.Car;
import com.autoservice.dto.CarResponse;
import com.autoservice.dto.CreateCarRequest;
import com.autoservice.mapper.CarMapper;
import com.autoservice.service.CarService;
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
@RequestMapping("/api/cars")
@RequiredArgsConstructor
public class CarController {

    private final CarService carService;
    private final CarMapper carMapper;

    @PostMapping
    public ResponseEntity<CarResponse> registerCar(@Valid @RequestBody CreateCarRequest request) {
        Car created = carService.registerCar(
                request.vinCode(),
                request.model(),
                request.brand(),
                request.year(),
                request.ownerId(),
                request.companyName()
        );
        CarResponse response = carMapper.toResponse(created);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{vinCode}")
                .buildAndExpand(created.getVinCode())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{vinCode}")
    public ResponseEntity<CarResponse> getCarByVin(@PathVariable String vinCode) {
        return ResponseEntity.ok(carMapper.toResponse(carService.getCarByVin(vinCode)));
    }

    @GetMapping
    public ResponseEntity<List<CarResponse>> getAllCars() {
        List<CarResponse> cars = carService.getAllCars().stream()
                .map(carMapper::toResponse)
                .toList();
        return ResponseEntity.ok(cars);
    }
}