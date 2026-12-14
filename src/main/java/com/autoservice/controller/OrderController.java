package com.autoservice.controller;

import com.autoservice.domain.Job;
import com.autoservice.domain.OrderStatus;
import com.autoservice.domain.ServiceOrder;
import com.autoservice.dto.AssignMechanicRequest;
import com.autoservice.dto.CreateJobRequest;
import com.autoservice.dto.CreateOrderRequest;
import com.autoservice.dto.OrderResponse;
import com.autoservice.dto.PagedResponse;
import com.autoservice.mapper.OrderMapper;
import com.autoservice.service.RepairOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    public static final int MAX_PAGE_SIZE = 50;

    private final RepairOrderService repairOrderService;
    private final OrderMapper orderMapper;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        ServiceOrder created = repairOrderService.createOrder(request.carVinCodes());
        OrderResponse response = orderMapper.toOrderResponse(created);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(orderMapper.toOrderResponse(repairOrderService.getOrderById(id)));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<OrderResponse>> getOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Integer size,
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        if (size != null && (size < 1 || size > MAX_PAGE_SIZE)) {
            throw new IllegalArgumentException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must not exceed " + MAX_PAGE_SIZE);
        }

        Page<OrderResponse> page = repairOrderService.getOrdersPage(status, pageable)
                .map(orderMapper::toOrderResponse);
        return ResponseEntity.ok(PagedResponse.from(page));
    }

    @PostMapping("/{id}/jobs")
    public ResponseEntity<OrderResponse> addJob(
            @PathVariable Long id,
            @Valid @RequestBody CreateJobRequest request
    ) {
        Job job = orderMapper.toDomainJob(request);
        ServiceOrder updated = repairOrderService.addJobToOrder(id, job);
        OrderResponse response = orderMapper.toOrderResponse(updated);

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .build()
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @PostMapping("/{id}/jobs/batch")
    public ResponseEntity<Void> addJobsBatch(
            @PathVariable Long id,
            @RequestBody @NotEmpty(message = "Jobs list cannot be empty") List<@Valid CreateJobRequest> requests
    ) {
        List<Job> jobs = requests.stream()
                .map(orderMapper::toDomainJob)
                .toList();
        repairOrderService.addJobsBatch(id, jobs);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/jobs/{jobId}/complete")
    public ResponseEntity<OrderResponse> completeJob(
            @PathVariable Long id,
            @PathVariable Long jobId
    ) {
        ServiceOrder updated = repairOrderService.markJobCompleted(id, jobId);
        return ResponseEntity.ok(orderMapper.toOrderResponse(updated));
    }

    @PostMapping("/{id}/diagnose")
    public ResponseEntity<OrderResponse> diagnoseOrder(@PathVariable Long id) {
        ServiceOrder updated = repairOrderService.diagnoseOrder(id);
        return ResponseEntity.ok(orderMapper.toOrderResponse(updated));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<OrderResponse> approveOrder(@PathVariable Long id) {
        ServiceOrder updated = repairOrderService.approveOrder(id);
        return ResponseEntity.ok(orderMapper.toOrderResponse(updated));
    }

    @PostMapping("/{id}/assign-mechanic")
    public ResponseEntity<OrderResponse> assignMechanic(
            @PathVariable Long id,
            @Valid @RequestBody AssignMechanicRequest request
    ) {
        ServiceOrder updated = repairOrderService.assignMechanic(id, request.mechanicId());
        return ResponseEntity.ok(orderMapper.toOrderResponse(updated));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<OrderResponse> startOrder(@PathVariable Long id) {
        ServiceOrder updated = repairOrderService.startOrder(id);
        return ResponseEntity.ok(orderMapper.toOrderResponse(updated));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<OrderResponse> completeOrder(@PathVariable Long id) {
        repairOrderService.completeServiceOrder(id);
        ServiceOrder completed = repairOrderService.getOrderById(id);
        return ResponseEntity.ok(orderMapper.toOrderResponse(completed));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long id) {
        ServiceOrder updated = repairOrderService.cancelOrder(id);
        return ResponseEntity.ok(orderMapper.toOrderResponse(updated));
    }
}