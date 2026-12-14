package com.autoservice.mapper;

import com.autoservice.domain.Car;
import com.autoservice.domain.Taxi;
import com.autoservice.dto.CarResponse;
import org.springframework.stereotype.Component;

@Component
public class CarMapper {

    public CarResponse toResponse(Car car) {
        String carType = (car instanceof Taxi) ? "TAXI" : "CAR";
        String companyName = (car instanceof Taxi taxi) ? taxi.getCompanyName() : null;

        return new CarResponse(
                car.getVinCode(),
                carType,
                car.getModel(),
                car.getBrand(),
                car.getYear(),
                car.getOwner().getId(),
                car.getOwner().getName(),
                companyName
        );
    }
}