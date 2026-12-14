package com.autoservice.service;

import com.autoservice.domain.Car;
import com.autoservice.domain.Job;
import com.autoservice.domain.Mechanic;
import com.autoservice.domain.OrderStatus;
import com.autoservice.domain.ServiceOrder;
import com.autoservice.exception.ResourceNotFoundException;
import com.autoservice.pricing.PriceCalculator;
import com.autoservice.repository.CarRepository;
import com.autoservice.repository.MechanicRepository;
import com.autoservice.repository.RepairOrderRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepairOrderService {

    private final RepairOrderRepository repairOrderRepository;
    private final PriceCalculator priceCalculator;
    private final MechanicRepository mechanicRepository;
    private final CarRepository carRepository;

    @Autowired
    public RepairOrderService(
            RepairOrderRepository repairOrderRepository,
            PriceCalculator priceCalculator,
            MechanicRepository mechanicRepository,
            CarRepository carRepository
    ) {
        this.repairOrderRepository = repairOrderRepository;
        this.priceCalculator = priceCalculator;
        this.mechanicRepository = mechanicRepository;
        this.carRepository = carRepository;
    }

    RepairOrderService(RepairOrderRepository repairOrderRepository, PriceCalculator priceCalculator) {
        this(repairOrderRepository, priceCalculator, null, null);
    }

    @Transactional
    public ServiceOrder createOrder(List<String> carVinCodes) {
        if (carVinCodes == null || carVinCodes.isEmpty()) {
            throw new IllegalArgumentException("At least one car VIN code is required");
        }

        List<Car> cars = new ArrayList<>();
        for (String vin : carVinCodes) {
            if (vin == null || vin.isBlank()) {
                throw new IllegalArgumentException("Car VIN code cannot be null or empty");
            }
            Car car = carRepository.findById(vin)
                    .orElseThrow(() -> new ResourceNotFoundException("Car not found with VIN: " + vin));
            cars.add(car);
        }

        ServiceOrder order = new ServiceOrder(cars.get(0));
        if (cars.size() > 1) {
            order.addCars(cars.subList(1, cars.size()));
        }
        return repairOrderRepository.save(order);
    }

    @Transactional
    public ServiceOrder saveOrder(ServiceOrder order) {
        if (order == null) {
            throw new IllegalArgumentException("Service order cannot be null");
        }
        return repairOrderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public ServiceOrder getOrderById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Order ID cannot be null");
        }
        return repairOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service order not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<ServiceOrder> getAllOrders() {
        return repairOrderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<ServiceOrder> findOrdersByStatus(OrderStatus status) {
        return repairOrderRepository.findByCurrentStatus(status);
    }

    @Transactional(readOnly = true)
    public Page<ServiceOrder> getOrdersPage(OrderStatus status, Pageable pageable) {
        if (status != null) {
            return repairOrderRepository.findByCurrentStatus(status, pageable);
        }
        return repairOrderRepository.findAll(pageable);
    }

    @Transactional
    public ServiceOrder addJobToOrder(Long orderId, Job job) {
        ServiceOrder order = getOrderById(orderId);
        order.addJob(job);
        return repairOrderRepository.saveAndFlush(order);
    }

    @Transactional
    public ServiceOrder addJobsBatch(Long orderId, List<Job> jobs) {
        if (orderId == null) {
            throw new IllegalArgumentException("Order ID cannot be null");
        }
        if (jobs == null || jobs.isEmpty()) {
            throw new IllegalArgumentException("Jobs list cannot be null or empty");
        }

        ServiceOrder order = getOrderById(orderId);
        jobs.forEach(order::addJob);
        return repairOrderRepository.saveAndFlush(order);
    }

    @Transactional
    public ServiceOrder markJobCompleted(Long orderId, Long jobId) {
        if (jobId == null) {
            throw new IllegalArgumentException("Job ID cannot be null");
        }
        ServiceOrder order = getOrderById(orderId);
        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Cannot modify jobs of order with status: " + order.getStatus().getOrderStatusName()
            );
        }

        Job targetJob = order.getJobs().stream()
                .filter(job -> Objects.equals(job.getId(), jobId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));

        targetJob.markCompleted();
        return repairOrderRepository.saveAndFlush(order);
    }

    @Transactional
    public ServiceOrder diagnoseOrder(Long orderId) {
        ServiceOrder order = getOrderById(orderId);
        order.diagnoseOrder();
        return repairOrderRepository.saveAndFlush(order);
    }

    @Transactional
    public ServiceOrder approveOrder(Long orderId) {
        ServiceOrder order = getOrderById(orderId);
        order.approveOrder();
        return repairOrderRepository.saveAndFlush(order);
    }

    @Transactional
    public ServiceOrder assignMechanic(Long orderId, Long mechanicId) {
        if (mechanicId == null) {
            throw new IllegalArgumentException("Mechanic ID cannot be null");
        }
        ServiceOrder order = getOrderById(orderId);
        Mechanic mechanic = mechanicRepository.findById(mechanicId)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic not found: " + mechanicId));

        order.assignMechanic(mechanic);
        return repairOrderRepository.saveAndFlush(order);
    }

    @Transactional
    public ServiceOrder startOrder(Long orderId) {
        ServiceOrder order = getOrderById(orderId);
        order.startProgress();
        return repairOrderRepository.saveAndFlush(order);
    }

    @Transactional
    public BigDecimal completeServiceOrder(Long orderId) {
        if (orderId == null) {
            throw new IllegalArgumentException("Order ID cannot be null");
        }

        ServiceOrder order = getOrderById(orderId);

        order.completeOrder();
        BigDecimal commercialPrice = priceCalculator.calculateCommercialPrice(order);
        order.setFinalPrice(commercialPrice);
        repairOrderRepository.save(order);
        return commercialPrice;
    }

    @Transactional
    public ServiceOrder cancelOrder(Long orderId) {
        ServiceOrder order = getOrderById(orderId);
        order.cancelOrder();
        return repairOrderRepository.saveAndFlush(order);
    }
}