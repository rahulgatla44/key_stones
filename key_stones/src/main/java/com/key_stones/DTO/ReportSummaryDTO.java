package com.key_stones.DTO;

import java.util.Map;

public class ReportSummaryDTO {

    private long totalWorkOrders;
    private long openWorkOrders;
    private long completedWorkOrders;
    private long cancelledWorkOrders;
    private long overdueWorkOrders;

    private Map<String, Long> statusCounts;

    public ReportSummaryDTO() {
    }

    public ReportSummaryDTO(
            long totalWorkOrders,
            long openWorkOrders,
            long completedWorkOrders,
            long cancelledWorkOrders,
            long overdueWorkOrders,
            Map<String, Long> statusCounts) {

        this.totalWorkOrders = totalWorkOrders;
        this.openWorkOrders = openWorkOrders;
        this.completedWorkOrders = completedWorkOrders;
        this.cancelledWorkOrders = cancelledWorkOrders;
        this.overdueWorkOrders = overdueWorkOrders;
        this.statusCounts = statusCounts;
    }

    public long getTotalWorkOrders() {
        return totalWorkOrders;
    }

    public void setTotalWorkOrders(long totalWorkOrders) {
        this.totalWorkOrders = totalWorkOrders;
    }

    public long getOpenWorkOrders() {
        return openWorkOrders;
    }

    public void setOpenWorkOrders(long openWorkOrders) {
        this.openWorkOrders = openWorkOrders;
    }

    public long getCompletedWorkOrders() {
        return completedWorkOrders;
    }

    public void setCompletedWorkOrders(long completedWorkOrders) {
        this.completedWorkOrders = completedWorkOrders;
    }

    public long getCancelledWorkOrders() {
        return cancelledWorkOrders;
    }

    public void setCancelledWorkOrders(long cancelledWorkOrders) {
        this.cancelledWorkOrders = cancelledWorkOrders;
    }

    public long getOverdueWorkOrders() {
        return overdueWorkOrders;
    }

    public void setOverdueWorkOrders(long overdueWorkOrders) {
        this.overdueWorkOrders = overdueWorkOrders;
    }

    public Map<String, Long> getStatusCounts() {
        return statusCounts;
    }

    public void setStatusCounts(Map<String, Long> statusCounts) {
        this.statusCounts = statusCounts;
    }
}