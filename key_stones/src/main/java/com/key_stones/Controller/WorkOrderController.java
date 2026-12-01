package com.key_stones.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.key_stones.DTO.WorkOrderDTO;
import com.key_stones.Entity.AssignmentRequest;
import com.key_stones.Entity.StatusChangeRequest;
import com.key_stones.Service.WorkOrderServiceImpl;

@RestController
@RequestMapping("/api/work-orders")
@CrossOrigin(origins = "http://localhost:5173")
public class WorkOrderController {

    private final WorkOrderServiceImpl workOrderService;

    public WorkOrderController(WorkOrderServiceImpl workOrderService) {
        this.workOrderService = workOrderService;
    }

    @PostMapping("/create")
    public ResponseEntity<WorkOrderDTO> createWorkOrder(
            @RequestBody WorkOrderDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workOrderService.createWorkOrder(dto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkOrderDTO> getWorkOrder(
            @PathVariable Long id) {

        return ResponseEntity.ok(workOrderService.getWorkOrder(id));
    }

    @GetMapping("/all")
    public ResponseEntity<List<WorkOrderDTO>> getAllWorkOrders() {

        return ResponseEntity.ok(workOrderService.getAllWO());
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<WorkOrderDTO> updateWorkOrder(
            @PathVariable Long id,
            @RequestBody WorkOrderDTO dto) {

        return ResponseEntity.ok(
                workOrderService.updateWorkOrder(id, dto));
    }

    @PutMapping("/assign/{id}")
    public ResponseEntity<WorkOrderDTO> assignWorkOrder(
            @PathVariable Long id,
            @RequestBody AssignmentRequest request,
            @RequestParam(defaultValue = "Admin") String performedBy) {

        return ResponseEntity.ok(
                workOrderService.assignWorkOrder(id, request, performedBy));
    }

    @PutMapping("/status/{id}")
    public ResponseEntity<WorkOrderDTO> changeStatus(
            @PathVariable Long id,
            @RequestBody StatusChangeRequest request,
            @RequestParam(defaultValue = "Admin") String performedBy) {

        return ResponseEntity.ok(
                workOrderService.changeStatus(id, request, performedBy));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteWorkOrder(
            @PathVariable Long id) {

        workOrderService.deleteWOrkOrder(id);

        return ResponseEntity.ok("Work Order deleted successfully");
    }
}