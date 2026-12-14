package com.autoservice.mapper;

import com.autoservice.domain.Job;
import com.autoservice.domain.ServiceOrder;
import com.autoservice.dto.CreateJobRequest;
import com.autoservice.dto.JobResponse;
import com.autoservice.dto.OrderResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderMapper {

    private final CarMapper carMapper;
    private final MechanicMapper mechanicMapper;

    public Job toDomainJob(CreateJobRequest request) {
        return new Job(
                request.name(),
                request.specialization(),
                request.workCost(),
                request.partsCost()
        );
    }

    public JobResponse toJobResponse(Job job) {
        return new JobResponse(
                job.getId(),
                job.getName(),
                job.getStatus(),
                job.getSpecialization(),
                job.getWorkCost(),
                job.getPartsCost(),
                job.getTotalCost()
        );
    }

    public OrderResponse toOrderResponse(ServiceOrder order) {
        List<JobResponse> jobResponses = order.getJobs().stream()
                .map(this::toJobResponse)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getCars().stream().map(carMapper::toResponse).toList(),
                order.getAssignedMechanic() != null
                        ? mechanicMapper.toResponse(order.getAssignedMechanic())
                        : null,
                jobResponses,
                order.calculateTotalCost(),
                order.getFinalPrice(),
                order.getCompletedAt(),
                order.getVersion()
        );
    }
}