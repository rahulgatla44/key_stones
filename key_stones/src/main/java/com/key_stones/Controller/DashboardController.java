package com.key_stones.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.key_stones.DTO.DashboardSummaryResponse;
import com.key_stones.Service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getDashboard(
            Authentication authentication) {

        String email = authentication.getName();

        DashboardSummaryResponse response =
                dashboardService.getDashboard(email);

        return ResponseEntity.ok(response);
    }
}