package com.autoservice.repository;

import com.autoservice.domain.OrderStatus;
import com.autoservice.domain.ServiceOrder;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairOrderRepository extends JpaRepository<ServiceOrder, Long> {
    List<ServiceOrder> findByCurrentStatus(OrderStatus status);

    Page<ServiceOrder> findByCurrentStatus(OrderStatus status, Pageable pageable);
}