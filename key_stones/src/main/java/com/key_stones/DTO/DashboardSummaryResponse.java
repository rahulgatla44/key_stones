package com.key_stones.DTO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record DashboardSummaryResponse(
        String role,
        long totalWorkOrders,
        long openWorkOrders,
        long completedWorkOrders,
        long overdueWorkOrders,
        Map<String, Long> statusCounts,
        List<WorkOrderItem> recentWorkOrders
) {
    public record WorkOrderItem(
            Long id,
            String workOrderCode,
            String title,
            String priority,
            String workStatus,
            Long customerId,
            Long siteId,
            Long technicianId,
            LocalDateTime slaDueDate
    ) {}
}
