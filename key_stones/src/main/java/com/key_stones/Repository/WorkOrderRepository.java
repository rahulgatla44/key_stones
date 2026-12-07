package com.key_stones.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.key_stones.Entity.WorkOrder;
import com.key_stones.ENUM.WorkStatus;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    Optional<WorkOrder> findByWorkOrderCode(String workOrderCode);

    boolean existsByWorkOrderCode(String workOrderCode);

    List<WorkOrder> findByCustomerId(Long customerId);

    List<WorkOrder> findBySiteId(Long siteId);

    List<WorkOrder> findByTechnicianId(Long technicianId);

    // Reports: count all work orders with a particular status
    long countByWorkStatus(WorkStatus workStatus);

    // Reports: count work orders whose SLA deadline has passed
    long countBySlaDueDateBeforeAndWorkStatusNotIn(
            LocalDateTime dateTime,
            Collection<WorkStatus> excludedStatuses
    );
}