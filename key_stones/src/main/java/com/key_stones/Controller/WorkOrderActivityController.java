
package com.key_stones.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.key_stones.Entity.WorkOrderActivity;
import com.key_stones.Repository.WorkOrderActivityRepository;

@RestController
@RequestMapping("/api/work-orders")
@CrossOrigin(origins = "http://localhost:5173")
public class WorkOrderActivityController {

    private final WorkOrderActivityRepository activityRepository;

    public WorkOrderActivityController(
            WorkOrderActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    @GetMapping("/{workOrderId}/activities")
    public ResponseEntity<List<WorkOrderActivity>> getActivities(
            @PathVariable Long workOrderId) {

        List<WorkOrderActivity> activities =
                activityRepository
                    .findByWorkOrderIdOrderByPerformedAtAsc(workOrderId);

        return ResponseEntity.ok(activities);
    }
}

