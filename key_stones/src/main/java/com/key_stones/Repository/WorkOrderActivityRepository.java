
package com.key_stones.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.key_stones.Entity.WorkOrderActivity;

@Repository
public interface WorkOrderActivityRepository
        extends JpaRepository<WorkOrderActivity, Long> {

    List<WorkOrderActivity>
        findByWorkOrderIdOrderByPerformedAtAsc(Long workOrderId);

    List<WorkOrderActivity>
        findByWorkOrderIdOrderByPerformedAtDesc(Long workOrderId);
}
