package com.key_stones.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.key_stones.Entity.WorkOrder;


@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {
	
	Optional<WorkOrder>findByWorkOrderCode(String workOrderCode);
	
	boolean existsByWorkOrderCode(String workOrderCode);

    List<WorkOrder> findByCustomerId(Long customerId);

    List<WorkOrder> findBySiteId(Long siteId);

    List<WorkOrder> findByTechnicianId(Long technicianId);
    

}
