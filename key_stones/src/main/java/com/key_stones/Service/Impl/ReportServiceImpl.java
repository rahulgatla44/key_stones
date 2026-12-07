package com.key_stones.Service.Impl;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.key_stones.DTO.ReportSummaryDTO;
import com.key_stones.ENUM.WorkStatus;
import com.key_stones.Repository.WorkOrderRepository;
import com.key_stones.Service.ReportService;

@Service
public class ReportServiceImpl implements ReportService {

    private final WorkOrderRepository workOrderRepository;

    public ReportServiceImpl(WorkOrderRepository workOrderRepository) {
        this.workOrderRepository = workOrderRepository;
    }

    @Override
    public ReportSummaryDTO getReportSummary() {

        long total = workOrderRepository.count();

        // Active work orders
        long open = workOrderRepository.countByWorkStatus(WorkStatus.NEW)
                + workOrderRepository.countByWorkStatus(WorkStatus.ASSIGNED)
                + workOrderRepository.countByWorkStatus(WorkStatus.IN_PROGRESS)
                + workOrderRepository.countByWorkStatus(WorkStatus.ON_HOLD);

        // Resolved work orders
        long completed = workOrderRepository.countByWorkStatus(WorkStatus.COMPLETED)
                + workOrderRepository.countByWorkStatus(WorkStatus.CLOSED);

        long cancelled = workOrderRepository.countByWorkStatus(WorkStatus.CANCELLED);

        // Exclude resolved and cancelled work orders from overdue count
        List<WorkStatus> excludedStatuses = List.of(
                WorkStatus.COMPLETED,
                WorkStatus.CLOSED,
                WorkStatus.CANCELLED
        );

        long overdue = workOrderRepository
                .countBySlaDueDateBeforeAndWorkStatusNotIn(
                        LocalDateTime.now(),
                        excludedStatuses
                );

        // Status breakdown for the chart
        Map<String, Long> statusCounts = new LinkedHashMap<>();

        for (WorkStatus status : WorkStatus.values()) {
            statusCounts.put(
                    status.name(),
                    workOrderRepository.countByWorkStatus(status)
            );
        }

        return new ReportSummaryDTO(
                total,
                open,
                completed,
                cancelled,
                overdue,
                statusCounts
        );
    }
}