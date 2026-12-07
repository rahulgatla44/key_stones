
package com.key_stones.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.key_stones.DTO.WorkOrderDTO;
import com.key_stones.ENUM.Priority;
import com.key_stones.ENUM.Role;
import com.key_stones.ENUM.WorkStatus;
import com.key_stones.Entity.AssignmentRequest;
import com.key_stones.Entity.Customer;
import com.key_stones.Entity.StatusChangeRequest;
import com.key_stones.Entity.Technician;
import com.key_stones.Entity.UserAuth;
import com.key_stones.Entity.WorkOrder;
import com.key_stones.Entity.WorkOrderActivity;
import com.key_stones.Entity.WorkOrderHistory;
import com.key_stones.Repository.CustomerRepository;
import com.key_stones.Repository.TechnicianRepository;
import com.key_stones.Repository.UserAuthRepository;
import com.key_stones.Repository.WorkOrderActivityRepository;
import com.key_stones.Repository.WorkOrderHistoryRepository;
import com.key_stones.Repository.WorkOrderRepository;
import com.key_stones.Security.WorkOrderWorkFlow;

@Service
public class WorkOrderServiceImpl {

    private final WorkOrderRepository workOrderRepo;
    private final WorkOrderHistoryRepository workOrderHistoryRepo;
    private final WorkOrderActivityRepository activityRepo;
    private final WorkOrderWorkFlow workFlow;

    private final CustomerRepository customerRepo;
    private final TechnicianRepository technicianRepo;
    private final UserAuthRepository userAuthRepo;

    public WorkOrderServiceImpl(
            WorkOrderRepository workOrderRepo,
            WorkOrderHistoryRepository workOrderHistoryRepo,
            WorkOrderActivityRepository activityRepo,
            WorkOrderWorkFlow workFlow,
            CustomerRepository customerRepo,
            TechnicianRepository technicianRepo,
            UserAuthRepository userAuthRepo) {

        this.workOrderRepo = workOrderRepo;
        this.workOrderHistoryRepo = workOrderHistoryRepo;
        this.activityRepo = activityRepo;
        this.workFlow = workFlow;
        this.customerRepo = customerRepo;
        this.technicianRepo = technicianRepo;
        this.userAuthRepo = userAuthRepo;
    }

    // =====================================================
    // CREATE WORK ORDER
    // =====================================================

    @Transactional
    public WorkOrderDTO createWorkOrder(
            WorkOrderDTO dto,
            String performedBy) {

        if (dto == null) {
            throw new IllegalArgumentException(
                    "Work Order request cannot be empty");
        }

        if (performedBy == null || performedBy.isBlank()) {
            throw new AccessDeniedException(
                    "Authenticated user is required");
        }

        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Work Order title is required");
        }

        if (dto.getPriority() == null) {
            throw new IllegalArgumentException(
                    "Work Order priority is required");
        }

        if (dto.getCustomerId() == null ||
                dto.getSiteId() == null ||
                dto.getTechnicianId() == null) {

            throw new IllegalArgumentException(
                    "Customer ID, Site ID and Technician ID are required");
        }

        WorkOrder wo = new WorkOrder();

        wo.setWorkOrderCode(dto.getWorkOrderCode());
        wo.setTitle(dto.getTitle());
        wo.setDescription(dto.getDescription());
        wo.setPriority(dto.getPriority());

        // New work orders must begin in NEW status.
        wo.setWorkStatus(WorkStatus.NEW);

        wo.setCustomerId(dto.getCustomerId());
        wo.setSiteId(dto.getSiteId());
        wo.setTechnicianId(dto.getTechnicianId());
        wo.setSlaDueDate(calculateSLA(dto.getPriority()));

        WorkOrder saved = workOrderRepo.save(wo);

        saveActivity(
                saved.getId(),
                "CREATED",
                "Work order " + saved.getTitle() + " was created.",
                performedBy,
                "Work order created");

        return mapToDTO(saved);
    }

    // =====================================================
    // SLA CALCULATION
    // =====================================================

    private LocalDateTime calculateSLA(Priority priority) {

        switch (priority) {
            case CRITICAL:
                return LocalDateTime.now().plusHours(6);

            case HIGH:
                return LocalDateTime.now().plusHours(12);

            case MEDIUM:
                return LocalDateTime.now().plusHours(24);

            case LOW:
                return LocalDateTime.now().plusHours(72);

            default:
                return LocalDateTime.now().plusHours(24);
        }
    }

    // =====================================================
    // GET SINGLE WORK ORDER
    // =====================================================

    @Transactional(readOnly = true)
    public WorkOrderDTO getWorkOrder(Long id, String email) {

        WorkOrder work = getAuthorizedWorkOrder(id, email);

        return mapToDTO(work);
    }

    // =====================================================
    // GET ALL WORK ORDERS BASED ON USER ROLE
    // =====================================================

    @Transactional(readOnly = true)
    public List<WorkOrderDTO> getAllWO(String email) {

        UserAuth user = getAuthenticatedUser(email);

        if (user.getRole() == null) {
            throw new AccessDeniedException(
                    "No role assigned to this account");
        }

        List<WorkOrder> workOrders;

        switch (user.getRole()) {

            case ADMIN:
            case MANAGER:
            case DISPATCHER:

                workOrders = workOrderRepo.findAll();
                break;

            case TECHNICIAN:

                Technician technician = technicianRepo.findByEmail(email)
                        .orElseThrow(() ->
                                new AccessDeniedException(
                                        "Technician profile not found"));

                workOrders = workOrderRepo.findByTechnicianId(
                        technician.getId());

                break;

            case CUSTOMER:

                Customer customer = customerRepo.findByUserEmail(email)
                        .orElseThrow(() ->
                                new AccessDeniedException(
                                        "Customer profile not found"));

                workOrders = workOrderRepo.findByCustomerId(
                        customer.getId());

                break;

            default:

                throw new AccessDeniedException(
                        "You are not authorized to view work orders");
        }

        return workOrders.stream()
                .map(this::mapToDTO)
                .toList();
    }

    // =====================================================
    // UPDATE WORK ORDER
    // =====================================================

    @Transactional
    public WorkOrderDTO updateWorkOrder(
            Long id,
            WorkOrderDTO dto,
            String performedBy) {

        if (dto == null) {
            throw new IllegalArgumentException(
                    "Update request cannot be empty");
        }

        WorkOrder work = getAuthorizedWorkOrder(id, performedBy);

        if (work.getWorkStatus() == WorkStatus.CLOSED ||
                work.getWorkStatus() == WorkStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Closed or Cancelled work order cannot be edited");
        }

        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Work Order title is required");
        }

        Priority oldPriority = work.getPriority();

        work.setTitle(dto.getTitle());
        work.setDescription(dto.getDescription());

        if (dto.getPriority() != null &&
                dto.getPriority() != oldPriority) {

            work.setPriority(dto.getPriority());
            work.setSlaDueDate(calculateSLA(dto.getPriority()));
        }

        WorkOrder updated = workOrderRepo.save(work);

        saveActivity(
                id,
                "UPDATED",
                "Work order details were updated.",
                performedBy,
                "Work order information updated");

        if (oldPriority != updated.getPriority()) {

            saveActivity(
                    id,
                    "PRIORITY_CHANGED",
                    "Priority changed from " + oldPriority +
                            " to " + updated.getPriority() + ".",
                    performedBy,
                    "Priority updated");
        }

        return mapToDTO(updated);
    }

    // =====================================================
    // ASSIGN OR REASSIGN TECHNICIAN
    // =====================================================

    @Transactional
    public WorkOrderDTO assignWorkOrder(
            Long id,
            AssignmentRequest request,
            String performedBy) {

        if (request == null || request.getTechnicianId() == null) {
            throw new IllegalArgumentException(
                    "Technician ID is required");
        }

        WorkOrder wo = getAuthorizedWorkOrder(id, performedBy);

        if (wo.getWorkStatus() == WorkStatus.CLOSED ||
                wo.getWorkStatus() == WorkStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Cannot assign a closed or cancelled work order");
        }

        Long oldTechnicianId = wo.getTechnicianId();
        WorkStatus oldStatus = wo.getWorkStatus();

        // Verify that the selected technician exists.
        Technician newTechnician = technicianRepo.findById(
                request.getTechnicianId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Technician not found"));

        if (!Boolean.TRUE.equals(newTechnician.getActive())) {
            throw new IllegalStateException(
                    "Cannot assign an inactive technician");
        }

        boolean reassigned = oldTechnicianId != null &&
                !oldTechnicianId.equals(request.getTechnicianId());

        if (oldTechnicianId != null &&
                oldTechnicianId.equals(request.getTechnicianId()) &&
                oldStatus == WorkStatus.ASSIGNED) {

            throw new IllegalStateException(
                    "This technician is already assigned");
        }

        wo.setTechnicianId(request.getTechnicianId());
        wo.setWorkStatus(WorkStatus.ASSIGNED);

        WorkOrder saved = workOrderRepo.save(wo);

        String action = reassigned
                ? "TECHNICIAN_REASSIGNED"
                : "TECHNICIAN_ASSIGNED";

        String description = reassigned
                ? "Technician was reassigned from ID " +
                    oldTechnicianId + " to ID " +
                    request.getTechnicianId() + "."
                : "Technician ID " +
                    request.getTechnicianId() + " was assigned.";

        saveActivity(
                id,
                action,
                description,
                performedBy,
                "Technician assignment updated");

        if (oldStatus != WorkStatus.ASSIGNED) {

            workHistory(
                    saved.getId(),
                    oldStatus,
                    WorkStatus.ASSIGNED,
                    performedBy,
                    "Technician assigned");
        }

        return mapToDTO(saved);
    }

    // =====================================================
    // CHANGE WORK ORDER STATUS
    // =====================================================

    @Transactional
    public WorkOrderDTO changeStatus(
            Long id,
            StatusChangeRequest request,
            String performedBy,
            Set<String> authorities) {

        if (request == null ||
                request.getStatus() == null ||
                request.getStatus().isBlank()) {

            throw new IllegalArgumentException(
                    "Work Order status is required");
        }

        if (authorities == null || authorities.isEmpty()) {
            throw new AccessDeniedException(
                    "User permissions are missing");
        }

        WorkOrder work = getAuthorizedWorkOrder(id, performedBy);

        WorkStatus from = work.getWorkStatus();
        WorkStatus to;

        try {
            to = WorkStatus.valueOf(
                    request.getStatus().trim().toUpperCase());

        } catch (IllegalArgumentException e) {

            throw new IllegalArgumentException(
                    "Invalid Work Order status");
        }

        if (from == to) {
            throw new IllegalStateException(
                    "Work Order is already in " + to + " status");
        }

        if (!workFlow.isAllowed(from, to)) {
            throw new IllegalStateException(
                    "Illegal status transition: " + from + " -> " + to);
        }

        String requiredPermission = getRequiredPermission(from, to);

        if (requiredPermission == null ||
                !authorities.contains(requiredPermission)) {

            throw new AccessDeniedException(
                    "You do not have permission for this status transition");
        }

        work.setWorkStatus(to);

        WorkOrder saved = workOrderRepo.save(work);

        workHistory(
                saved.getId(),
                from,
                to,
                performedBy,
                request.getNote());

        saveActivity(
                id,
                "STATUS_CHANGED",
                "Status changed from " + from + " to " + to + ".",
                performedBy,
                request.getNote());

        return mapToDTO(saved);
    }

    // =====================================================
    // REQUIRED PERMISSION FOR STATUS TRANSITION
    // =====================================================

    private String getRequiredPermission(
            WorkStatus from,
            WorkStatus to) {

        if (from == WorkStatus.ASSIGNED &&
                to == WorkStatus.IN_PROGRESS) {

            return "START_WORK";
        }

        if (from == WorkStatus.IN_PROGRESS &&
                to == WorkStatus.ON_HOLD) {

            return "HOLD_WORK";
        }

        if (from == WorkStatus.ON_HOLD &&
                to == WorkStatus.IN_PROGRESS) {

            return "RESUME_WORK";
        }

        if (from == WorkStatus.IN_PROGRESS &&
                to == WorkStatus.COMPLETED) {

            return "COMPLETE_WORK";
        }

        if (to == WorkStatus.CANCELLED) {
            return "CANCEL_WO";
        }

        if (from == WorkStatus.COMPLETED &&
                to == WorkStatus.CLOSED) {

            return "CLOSE_WO";
        }

        return null;
    }

    // =====================================================
    // DELETE WORK ORDER
    // =====================================================

    @Transactional
    public void deleteWOrkOrder(
            Long id,
            String performedBy) {

        WorkOrder wo = getAuthorizedWorkOrder(id, performedBy);

        if (wo.getWorkStatus() == WorkStatus.CLOSED) {
            throw new IllegalStateException(
                    "Closed Work Order cannot be deleted");
        }

        saveActivity(
                id,
                "DELETED",
                "Work order " + wo.getTitle() + " was deleted.",
                performedBy,
                "Work order deleted");

        workOrderRepo.delete(wo);
    }

    // =====================================================
    // GET AUTHENTICATED USER
    // =====================================================

    private UserAuth getAuthenticatedUser(String email) {

        if (email == null || email.isBlank()) {
            throw new AccessDeniedException(
                    "Authenticated user email is required");
        }

        return userAuthRepo.findByUserEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found"));
    }

    // =====================================================
    // CHECK WORK ORDER OWNERSHIP
    // =====================================================

    private WorkOrder getAuthorizedWorkOrder(
            Long id,
            String email) {

        UserAuth user = getAuthenticatedUser(email);

        if (user.getRole() == null) {
            throw new AccessDeniedException(
                    "No role assigned to this account");
        }

        Role role = user.getRole();

        WorkOrder work = findingWO(id);

        // Admin, Manager and Dispatcher can access all work orders.
        if (role == Role.ADMIN ||
                role == Role.MANAGER ||
                role == Role.DISPATCHER) {

            return work;
        }

        // Technician can access only assigned work orders.
        if (role == Role.TECHNICIAN) {

            Technician technician = technicianRepo.findByEmail(email)
                    .orElseThrow(() ->
                            new AccessDeniedException(
                                    "Technician profile not found"));

            if (work.getTechnicianId() == null ||
                    !technician.getId().equals(work.getTechnicianId())) {

                throw new AccessDeniedException(
                        "You can only access work orders assigned to you");
            }

            return work;
        }

        // Customer can access only their own work orders.
        if (role == Role.CUSTOMER) {

            Customer customer = customerRepo.findByUserEmail(email)
                    .orElseThrow(() ->
                            new AccessDeniedException(
                                    "Customer profile not found"));

            if (work.getCustomerId() == null ||
                    !customer.getId().equals(work.getCustomerId())) {

                throw new AccessDeniedException(
                        "You can only access your own work orders");
            }

            return work;
        }

        throw new AccessDeniedException(
                "You are not authorized to access this work order");
    }

    // =====================================================
    // FIND WORK ORDER
    // =====================================================

    private WorkOrder findingWO(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Work Order ID cannot be empty");
        }

        return workOrderRepo.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Work Order not found with ID: " + id));
    }

    // =====================================================
    // SAVE WORK ORDER ACTIVITY
    // =====================================================

    private void saveActivity(
            Long workOrderId,
            String actionType,
            String description,
            String performedBy,
            String note) {

        WorkOrderActivity activity = new WorkOrderActivity();

        activity.setWorkOrderId(workOrderId);
        activity.setActionType(actionType);
        activity.setDescription(description);
        activity.setPerformedBy(performedBy);
        activity.setPerformedAt(LocalDateTime.now());
        activity.setNote(note);

        activityRepo.save(activity);
    }

    // =====================================================
    // SAVE WORK ORDER STATUS HISTORY
    // =====================================================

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

    // =====================================================
    // ENTITY TO DTO
    // =====================================================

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
