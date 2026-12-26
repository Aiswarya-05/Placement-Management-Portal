
package com.aiswarya.placementportal.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.aiswarya.placementportal.dto.ApplicationResponse;
import com.aiswarya.placementportal.entity.Application;
import com.aiswarya.placementportal.entity.Student;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.service.ApplicationService;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final StudentRepository studentRepository;

    public ApplicationController(
            ApplicationService applicationService,
            StudentRepository studentRepository) {

        this.applicationService = applicationService;
        this.studentRepository = studentRepository;
    }

    @PostMapping("/{jobId}")
    public Application applyForJob(
            @PathVariable Long jobId,
            Authentication authentication) {

        String email = authentication.getName();

        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found"));

        return applicationService.apply(student.getId(), jobId);
    }

    @GetMapping("/my-applications")
    public List<ApplicationResponse> getMyApplications(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            Authentication authentication) {

        String email = authentication.getName();

        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found"));

        return applicationService.getStudentApplications(
                student.getId(), keyword, status);
    }

    @GetMapping("/all")
    public List<ApplicationResponse> getAllApplications(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return applicationService.getAllApplications(keyword, status);
    }

    @GetMapping("/{applicationId}")
    public ApplicationResponse getApplicationById(
            @PathVariable Long applicationId,
            Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        return applicationService.getApplicationById(
                applicationId,
                authentication.getName(),
                isAdmin);
    }

    @PutMapping("/{applicationId}/status")
    public ApplicationResponse updateApplicationStatus(
            @PathVariable Long applicationId,
            @RequestParam String status) {

        return applicationService.updateApplicationStatus(
                applicationId, status);
    }
}
