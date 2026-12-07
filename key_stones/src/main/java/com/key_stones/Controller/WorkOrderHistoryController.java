
package com.key_stones.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.key_stones.Entity.WorkOrderHistory;
import com.key_stones.Repository.WorkOrderHistoryRepository;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderHistoryController {

    private final WorkOrderHistoryRepository historyRepository;

    public WorkOrderHistoryController(
            WorkOrderHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @GetMapping("/{workOrderId}/history")
    public ResponseEntity<List<WorkOrderHistory>> getHistory(
            @PathVariable Long workOrderId) {

        List<WorkOrderHistory> history =
                historyRepository
                .findByWorkOrderIdOrderByChangedAtAsc(workOrderId);

        return ResponseEntity.ok(history);
    }
}

