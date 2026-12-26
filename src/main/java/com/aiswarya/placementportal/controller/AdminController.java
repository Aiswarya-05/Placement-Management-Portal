
package com.aiswarya.placementportal.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.aiswarya.placementportal.dto.ApplicationResponse;
import com.aiswarya.placementportal.dto.ApplicationStatusUpdateDTO;
import com.aiswarya.placementportal.service.ApplicationService;
import com.aiswarya.placementportal.dto.AdminDashboardDTO;
import com.aiswarya.placementportal.service.AdminDashboardService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ApplicationService applicationService;
    private final AdminDashboardService adminDashboardService;

    public AdminController(
            ApplicationService applicationService,
            AdminDashboardService adminDashboardService) {

        this.applicationService = applicationService;
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardDTO adminDashboard() {

        return adminDashboardService.getDashboard();
    }

    @GetMapping("/applications")
    public List<ApplicationResponse> getAllApplications(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return applicationService.getAllApplications(keyword, status);
    }

    @PutMapping("/applications/{id}/status")
    public ApplicationResponse updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationStatusUpdateDTO request) {

        return applicationService.updateApplicationStatus(
                id,
                request.getStatus());
    }
}
