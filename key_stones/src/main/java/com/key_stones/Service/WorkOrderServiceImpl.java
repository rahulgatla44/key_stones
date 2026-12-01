
package com.key_stones.Service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.key_stones.DTO.WorkOrderDTO;
import com.key_stones.ENUM.Priority;
import com.key_stones.ENUM.WorkStatus;
import com.key_stones.Entity.AssignmentRequest;
import com.key_stones.Entity.StatusChangeRequest;
import com.key_stones.Entity.WorkOrder;
import com.key_stones.Entity.WorkOrderHistory;
import com.key_stones.Repository.WorkOrderHistoryRepository;
import com.key_stones.Repository.WorkOrderRepository;
import com.key_stones.Security.WorkOrderWorkFlow;

@Service
public class WorkOrderServiceImpl {

    private final WorkOrderRepository workOrderRepo;
    private final WorkOrderHistoryRepository workOrderHistoryRepo;
    private final WorkOrderWorkFlow workFlow;

    // Constructor injection
    public WorkOrderServiceImpl(
            WorkOrderRepository workOrderRepo,
            WorkOrderHistoryRepository workOrderHistoryRepo,
            WorkOrderWorkFlow workFlow) {

        this.workOrderRepo = workOrderRepo;
        this.workOrderHistoryRepo = workOrderHistoryRepo;
        this.workFlow = workFlow;
    }

    // CREATE WORK ORDER
    @Transactional
    public WorkOrderDTO createWorkOrder(WorkOrderDTO workOrder) {

        if (workOrder == null) {
            throw new RuntimeException("Work Order request cannot be empty");
        }

        if (workOrder.getTitle() == null ||
                workOrder.getTitle().trim().isEmpty()) {
            throw new RuntimeException("Work Order title is required");
        }

        if (workOrder.getPriority() == null) {
            throw new RuntimeException("Work Order priority is required");
        }

        if (workOrder.getCustomerId() == null ||
                workOrder.getSiteId() == null ||
                workOrder.getTechnicianId() == null) {
            throw new RuntimeException(
                    "Customer ID, Site ID and Technician ID are required");
        }

        WorkOrder wo = new WorkOrder();

        wo.setWorkOrderCode(workOrder.getWorkOrderCode());
        wo.setTitle(workOrder.getTitle());
        wo.setDescription(workOrder.getDescription());
        wo.setPriority(workOrder.getPriority());

        wo.setWorkStatus(
                workOrder.getStatus() != null
                        ? workOrder.getStatus()
                        : WorkStatus.NEW);

        wo.setCustomerId(workOrder.getCustomerId());
        wo.setSiteId(workOrder.getSiteId());
        wo.setTechnicianId(workOrder.getTechnicianId());

        wo.setSlaDueDate(calculateSLA(workOrder.getPriority()));

        // WorkOrder @PrePersist generates code and timestamps
        WorkOrder saved = workOrderRepo.save(wo);

        return mapToDTO(saved);
    }

    // CALCULATE SLA
    private LocalDateTime calculateSLA(Priority priority) {

        LocalDateTime now = LocalDateTime.now();

        switch (priority) {
            case CRITICAL:
                return now.plusHours(6);

            case HIGH:
                return now.plusHours(12);

            case MEDIUM:
                return now.plusHours(24);

            case LOW:
                return now.plusHours(72);

            default:
                return now.plusHours(24);
        }
    }

    // GET WORK ORDER BY ID
    @Transactional(readOnly = true)
    public WorkOrderDTO getWorkOrder(Long id) {

        WorkOrder workOrder = findingWO(id);

        return mapToDTO(workOrder);
    }

    // GET ALL WORK ORDERS
    @Transactional(readOnly = true)
    public List<WorkOrderDTO> getAllWO() {

        return workOrderRepo.findAll()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    // UPDATE WORK ORDER
    @Transactional
    public WorkOrderDTO updateWorkOrder(Long id, WorkOrderDTO woDTO) {

        if (woDTO == null) {
            throw new RuntimeException("Update request cannot be empty");
        }

        WorkOrder workOrder = findingWO(id);

        if (workOrder.getWorkStatus() == WorkStatus.CLOSED ||
                workOrder.getWorkStatus() == WorkStatus.CANCELLED) {

            throw new RuntimeException(
                    "Closed or Cancelled work order cannot be edited");
        }

        if (woDTO.getTitle() == null ||
                woDTO.getTitle().trim().isEmpty()) {

            throw new RuntimeException("Work Order title is required");
        }

        workOrder.setTitle(woDTO.getTitle());
        workOrder.setDescription(woDTO.getDescription());

        if (woDTO.getPriority() != null) {

            workOrder.setPriority(woDTO.getPriority());
            workOrder.setSlaDueDate(
                    calculateSLA(woDTO.getPriority()));
        }

        WorkOrder updated = workOrderRepo.save(workOrder);

        return mapToDTO(updated);
    }

    // ASSIGN TECHNICIAN
    @Transactional
    public WorkOrderDTO assignWorkOrder(
            Long id,
            AssignmentRequest request,
            String performedBy) {

        if (request == null || request.getTechnicianId() == null) {
            throw new RuntimeException("Technician ID is required");
        }

        WorkOrder wo = findingWO(id);

        if (wo.getWorkStatus() == WorkStatus.CLOSED ||
                wo.getWorkStatus() == WorkStatus.CANCELLED) {

            throw new RuntimeException(
                    "Cannot assign a closed or cancelled work order");
        }

        WorkStatus oldStatus = wo.getWorkStatus();

        wo.setTechnicianId(request.getTechnicianId());
        wo.setWorkStatus(WorkStatus.ASSIGNED);

        WorkOrder saved = workOrderRepo.save(wo);

        workHistory(
                saved.getId(),
                oldStatus,
                WorkStatus.ASSIGNED,
                performedBy,
                "Technician assigned");

        return mapToDTO(saved);
    }

    // CHANGE WORK ORDER STATUS
    @Transactional
    public WorkOrderDTO changeStatus(
            Long id,
            StatusChangeRequest changeRequest,
            String performedBy) {

        if (changeRequest == null ||
                changeRequest.getStatus() == null ||
                changeRequest.getStatus().trim().isEmpty()) {

            throw new RuntimeException("Work Order status is required");
        }

        WorkOrder work = findingWO(id);

        WorkStatus from = work.getWorkStatus();
        WorkStatus to;

        try {
            to = WorkStatus.valueOf(
                    changeRequest.getStatus().trim().toUpperCase());

        } catch (IllegalArgumentException e) {

            throw new RuntimeException("Invalid Work Order status");
        }

        if (!workFlow.isAllowed(from, to)) {

            throw new RuntimeException(
                    "Illegal status transition: " + from + " -> " + to);
        }

        work.setWorkStatus(to);

        WorkOrder saved = workOrderRepo.save(work);

        workHistory(
                saved.getId(),
                from,
                to,
                performedBy,
                changeRequest.getNote());

        return mapToDTO(saved);
    }

    // DELETE WORK ORDER
    @Transactional
    public void deleteWOrkOrder(Long id) {

        WorkOrder wo = findingWO(id);

        if (wo.getWorkStatus() == WorkStatus.CLOSED) {
            throw new RuntimeException(
                    "Closed Work Order cannot be deleted");
        }

        workOrderRepo.delete(wo);
    }

    // SAVE WORK ORDER HISTORY
    private void workHistory(
            Long workOrderId,
            WorkStatus from,
            WorkStatus to,
            String performedBy,
            String note) {

        WorkOrderHistory history = new WorkOrderHistory();

        history.setWorkOrderId(workOrderId);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setChangedBy(performedBy);
        history.setNote(note);
        history.setChangedAt(LocalDateTime.now());

        workOrderHistoryRepo.save(history);
    }

    // FIND WORK ORDER
    private WorkOrder findingWO(Long id) {

        if (id == null) {
            throw new RuntimeException("Work Order ID cannot be empty");
        }

        return workOrderRepo.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Work Order not found with ID: " + id));
    }

    // CONVERT ENTITY TO DTO
    private WorkOrderDTO mapToDTO(WorkOrder work) {

        WorkOrderDTO dto = new WorkOrderDTO();

        dto.setId(work.getId());
        dto.setWorkOrderCode(work.getWorkOrderCode());
        dto.setTitle(work.getTitle());
        dto.setDescription(work.getDescription());
        dto.setPriority(work.getPriority());
        dto.setStatus(work.getWorkStatus());

        dto.setCustomerId(work.getCustomerId());
        dto.setSiteId(work.getSiteId());
        dto.setTechnicianId(work.getTechnicianId());

        dto.setSlaDueDate(work.getSlaDueDate());

        dto.setCreateAt(work.getCreatedAt());
        dto.setUpdateAt(work.getUpdatedAt());

        return dto;
    }
}
