package com.autoservice.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("unit")
class DomainValidationParameterizedTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void clientConstructor_invalidName_throwsIllegalArgumentException(String invalidName) {
        assertThrows(IllegalArgumentException.class, () -> new Client(invalidName));
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    void clientConstructor_nonPositiveId_throwsIllegalArgumentException(long invalidId) {
        assertThrows(IllegalArgumentException.class, () -> new Client(invalidId, "Valid Name"));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "NULL, Mustang, Ford, 2021",
            "'   ', Mustang, Ford, 2021",
            "VIN123, NULL, Ford, 2021",
            "VIN123, '  ', Ford, 2021",
            "VIN123, Mustang, NULL, 2021",
            "VIN123, Mustang, '  ', 2021",
            "VIN123, Mustang, Ford, 1885",
            "VIN123, Mustang, Ford, 2099"
    })
    void carConstructor_invalidArguments_throwsIllegalArgumentException(
            String vin, String model, String brand, int year
    ) {
        Client owner = new Client(1L, "Owner");
        assertThrows(IllegalArgumentException.class, () -> new Car(vin, model, brand, year, owner));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void taxiConstructor_invalidCompanyName_throwsIllegalArgumentException(String invalidCompany) {
        Client owner = new Client(1L, "Owner");
        assertThrows(IllegalArgumentException.class,
                () -> new Taxi("TAXI-1", "Camry", "Toyota", 2022, owner, invalidCompany));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void mechanicConstructor_invalidName_throwsIllegalArgumentException(String invalidName) {
        assertThrows(IllegalArgumentException.class,
                () -> new Mechanic(invalidName, List.of(Specialization.ENGINE_REPAIR)));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "NULL, 100.00, 50.00",
            "'   ', 100.00, 50.00",
            "Oil Change, -0.01, 50.00",
            "Oil Change, 100.00, -1.00",
            "Oil Change, NULL, 50.00",
            "Oil Change, 100.00, NULL"
    })
    void jobConstructor_invalidArguments_throwsIllegalArgumentException(
            String name, BigDecimal workCost, BigDecimal partsCost
    ) {
        assertThrows(IllegalArgumentException.class,
                () -> new Job(name, Specialization.ENGINE_REPAIR, workCost, partsCost));
    }
}