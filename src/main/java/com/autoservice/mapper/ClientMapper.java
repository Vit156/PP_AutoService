package com.autoservice.mapper;

import com.autoservice.domain.Client;
import com.autoservice.dto.ClientResponse;
import org.springframework.stereotype.Component;

@Component
public class ClientMapper {

    public ClientResponse toResponse(Client client) {
        return new ClientResponse(
                client.getId(),
                client.getName(),
                client.getCompletedRepairs(),
                client.getLoyaltyDiscountPercentage()
        );
    }
}