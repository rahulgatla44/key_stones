package com.key_stones.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.key_stones.DTO.DashboardSummaryResponse;
import com.key_stones.DTO.DashboardSummaryResponse.WorkOrderItem;
import com.key_stones.ENUM.Role;
import com.key_stones.ENUM.WorkStatus;
import com.key_stones.Entity.Customer;
import com.key_stones.Entity.Technician;
import com.key_stones.Entity.UserAuth;
import com.key_stones.Entity.WorkOrder;
import com.key_stones.Repository.CustomerRepository;
import com.key_stones.Repository.TechnicianRepository;
import com.key_stones.Repository.UserAuthRepository;
import com.key_stones.Repository.WorkOrderRepository;

@Service
public class DashboardService {

    private final WorkOrderRepository workOrderRepository;
    private final UserAuthRepository userAuthRepository;
    private final TechnicianRepository technicianRepository;
    private final CustomerRepository customerRepository;

    public DashboardService(
            WorkOrderRepository workOrderRepository,
            UserAuthRepository userAuthRepository,
            TechnicianRepository technicianRepository,
            CustomerRepository customerRepository) {

        this.workOrderRepository = workOrderRepository;
        this.userAuthRepository = userAuthRepository;
        this.technicianRepository = technicianRepository;
        this.customerRepository = customerRepository;
    }

    public DashboardSummaryResponse getDashboard(String email) {

        UserAuth user = userAuthRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        Role role = user.getRole();
        
        if (role == null) {
            throw new IllegalStateException(
                "No role assigned to this user account"
            );
        }

        List<WorkOrder> workOrders;

        switch (role) {

            case ADMIN:
            case MANAGER:
            case DISPATCHER:
                workOrders = workOrderRepository.findAll();
                break;

            case TECHNICIAN:
                Technician technician = technicianRepository
                        .findByEmail(email)
                        .orElseThrow(() ->
                                new UsernameNotFoundException(
                                        "Technician profile not found"));

                workOrders = workOrderRepository
                        .findByTechnicianId(technician.getId());
                break;

            case CUSTOMER:
                Customer customer = customerRepository
                        .findByUserEmail(email)
                        .orElseThrow(() ->
                                new UsernameNotFoundException(
                                        "Customer profile not found"));

                workOrders = workOrderRepository
                        .findByCustomerId(customer.getId());
                break;

            default:
                workOrders = Collections.emptyList();
        }

        return buildSummary(role, workOrders);
    }

    private DashboardSummaryResponse buildSummary(
            Role role,
            List<WorkOrder> workOrders) {

        LocalDateTime now = LocalDateTime.now();

        long total = workOrders.size();

        long completed = workOrders.stream()
                .filter(w -> w.getWorkStatus() == WorkStatus.COMPLETED)
                .count();

        long open = workOrders.stream()
                .filter(w -> w.getWorkStatus() != WorkStatus.COMPLETED
                        && w.getWorkStatus() != WorkStatus.CANCELLED
                        && w.getWorkStatus() != WorkStatus.CLOSED)
                .count();

        long overdue = workOrders.stream()
                .filter(w -> w.getSlaDueDate() != null)
                .filter(w -> w.getSlaDueDate().isBefore(now))
                .filter(w -> w.getWorkStatus() != WorkStatus.COMPLETED
                        && w.getWorkStatus() != WorkStatus.CANCELLED
                        && w.getWorkStatus() != WorkStatus.CLOSED)
                .count();

        Map<String, Long> statusCounts =
                Arrays.stream(WorkStatus.values())
                        .collect(Collectors.toMap(
                                Enum::name,
                                status -> workOrders.stream()
                                        .filter(w ->
                                                w.getWorkStatus() == status)
                                        .count()
                        ));

        List<WorkOrderItem> recentWorkOrders = workOrders.stream()
                .sorted(Comparator.comparing(
                        WorkOrder::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .map(w -> new WorkOrderItem(
                        w.getId(),
                        w.getWorkOrderCode(),
                        w.getTitle(),
                        w.getPriority() == null
                                ? null : w.getPriority().name(),
                        w.getWorkStatus() == null
                                ? null : w.getWorkStatus().name(),
                        w.getCustomerId(),
                        w.getSiteId(),
                        w.getTechnicianId(),
                        w.getSlaDueDate()
                ))
                .toList();

        return new DashboardSummaryResponse(
                role.name(),
                total,
                open,
                completed,
                overdue,
                statusCounts,
                recentWorkOrders
        );
    }
}