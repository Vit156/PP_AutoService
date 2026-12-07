package com.autoservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@DiscriminatorValue("TAXI")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@ToString(callSuper = true)

public class Taxi extends Car {

    @Column(name = "company_name")
    private String companyName;


    public Taxi(String vinCode, String model, String brand, int year, Client client, String companyName) {
        super(vinCode, model, brand, year, client);
        if (companyName == null || companyName.isBlank()) {
            throw new IllegalArgumentException("Taxi company name cannot be null or empty");
        }
        this.companyName = companyName;
    }

    public void setCompanyName(String companyName) {
        if (companyName == null || companyName.isBlank()) {
            throw new IllegalArgumentException("Taxi company name cannot be null or empty");
        }
        this.companyName = companyName;
    }
}