
package com.key_stones.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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

    // ADMIN, MANAGER, DISPATCHER
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('CREATE_WO')")
    public ResponseEntity<WorkOrderDTO> createWorkOrder(
            @RequestBody WorkOrderDTO dto,
            Authentication authentication) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workOrderService.createWorkOrder(
                        dto, authentication.getName()));
    }

    // Users with work-order viewing permission
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('VIEW_WO', 'VIEW_OWN_REQUEST')")
    public ResponseEntity<WorkOrderDTO> getWorkOrder(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                workOrderService.getWorkOrder(id, authentication.getName()));
    }
    
    @GetMapping("/all")
    @PreAuthorize("hasAnyAuthority('VIEW_WO', 'VIEW_OWN_REQUEST')")
    public ResponseEntity<List<WorkOrderDTO>> getAllWorkOrders(
            Authentication authentication) {

        return ResponseEntity.ok(
                workOrderService.getAllWO(authentication.getName()));
    }

   

    // ADMIN, MANAGER
    @PutMapping("/update/{id}")
    @PreAuthorize("hasAuthority('UPDATE_WO')")
    public ResponseEntity<WorkOrderDTO> updateWorkOrder(
            @PathVariable Long id,
            @RequestBody WorkOrderDTO dto,
            Authentication authentication) {

        return ResponseEntity.ok(
                workOrderService.updateWorkOrder(
                        id, dto, authentication.getName()));
    }

    // ADMIN, MANAGER, DISPATCHER
    @PutMapping("/assign/{id}")
    @PreAuthorize("hasAuthority('ASSIGN_WO')")
    public ResponseEntity<WorkOrderDTO> assignWorkOrder(
            @PathVariable Long id,
            @RequestBody AssignmentRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                workOrderService.assignWorkOrder(
                        id, request, authentication.getName()));
    }

    // Only users with an applicable work-status permission

@PutMapping("/status/{id}")
@PreAuthorize("isAuthenticated()")
public ResponseEntity<WorkOrderDTO> changeStatus(
        @PathVariable Long id,
        @RequestBody StatusChangeRequest request,
        Authentication authentication) {

    var authorities = authentication.getAuthorities()
            .stream()
            .map(authority -> authority.getAuthority())
            .collect(java.util.stream.Collectors.toSet());

    return ResponseEntity.ok(workOrderService.changeStatus(
                    id,
                    request,
                    authentication.getName(),
                    authorities));
}


    // Requires DELETE_WO to be added to the Permissions enum
    // and granted only to ADMIN.
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasAuthority('DELETE_WO')")
    public ResponseEntity<String> deleteWorkOrder(
            @PathVariable Long id,
            Authentication authentication) {

        workOrderService.deleteWOrkOrder(
                id, authentication.getName());

        return ResponseEntity.ok("Work Order deleted successfully");
    }
}
