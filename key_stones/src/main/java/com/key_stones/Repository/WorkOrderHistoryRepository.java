package com.key_stones.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.key_stones.Entity.WorkOrderHistory;

@Repository
public interface WorkOrderHistoryRepository
        extends JpaRepository<WorkOrderHistory, Long> {

    List<WorkOrderHistory> findByWorkOrderId(Long workOrderId);

    List<WorkOrderHistory> findByWorkOrderIdOrderByChangedAtAsc(Long workOrderId);

    List<WorkOrderHistory> findByWorkOrderIdOrderByChangedAtDesc(Long workOrderId);
}