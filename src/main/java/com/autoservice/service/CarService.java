package com.autoservice.service;

import com.autoservice.domain.Car;
import com.autoservice.domain.Client;
import com.autoservice.domain.Taxi;
import com.autoservice.exception.DuplicateResourceException;
import com.autoservice.exception.ResourceNotFoundException;
import com.autoservice.repository.CarRepository;
import com.autoservice.repository.ClientRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CarService {

    private final CarRepository carRepository;
    private final ClientRepository clientRepository;

    @Transactional
    public Car registerCar(String vinCode, String model, String brand, int year, Long ownerId, String companyName) {
        if (vinCode == null || vinCode.isBlank()) {
            throw new IllegalArgumentException("VIN code cannot be null or empty");
        }
        if (ownerId == null) {
            throw new IllegalArgumentException("Owner ID cannot be null");
        }
        if (carRepository.existsById(vinCode)) {
            throw new DuplicateResourceException("Car with VIN code already exists: " + vinCode);
        }

        Client owner = clientRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found: " + ownerId));

        Car car = (companyName != null && !companyName.isBlank())
                ? new Taxi(vinCode, model, brand, year, owner, companyName)
                : new Car(vinCode, model, brand, year, owner);

        return carRepository.save(car);
    }

    @Transactional(readOnly = true)
    public Car getCarByVin(String vinCode) {
        if (vinCode == null || vinCode.isBlank()) {
            throw new IllegalArgumentException("VIN code cannot be null or empty");
        }
        return carRepository.findById(vinCode)
                .orElseThrow(() -> new ResourceNotFoundException("Car not found with VIN: " + vinCode));
    }

    @Transactional(readOnly = true)
    public List<Car> getAllCars() {
        return carRepository.findAll();
    }
}