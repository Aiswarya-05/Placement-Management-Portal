
package com.aiswarya.placementportal.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.aiswarya.placementportal.entity.Application;
import com.aiswarya.placementportal.entity.ApplicationStatusHistory;
import com.aiswarya.placementportal.entity.Job;
import com.aiswarya.placementportal.entity.Student;

import com.aiswarya.placementportal.dto.ApplicationResponse;
import com.aiswarya.placementportal.dto.ApplicationStatusEventDTO;

import com.aiswarya.placementportal.repository.ApplicationRepository;
import com.aiswarya.placementportal.repository.ApplicationStatusHistoryRepository;
import com.aiswarya.placementportal.repository.JobRepository;
import com.aiswarya.placementportal.repository.StudentRepository;

@Service
public class ApplicationService {

    private static final List<String> ALLOWED_STATUSES = List.of(
            "APPLIED",
            "UNDER_REVIEW",
            "SHORTLISTED",
            "SELECTED",
            "REJECTED");

    private static final Map<String, List<String>> ALLOWED_TRANSITIONS = Map.of(
            "APPLIED", List.of("UNDER_REVIEW", "SHORTLISTED", "REJECTED"),
            "UNDER_REVIEW", List.of("SHORTLISTED", "SELECTED", "REJECTED"),
            "SHORTLISTED", List.of("SELECTED", "REJECTED"),
            "SELECTED", List.of(),
            "REJECTED", List.of());

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final JobRepository jobRepository;
    private final StudentRepository studentRepository;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            JobRepository jobRepository,
            StudentRepository studentRepository) {

        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
    }

    // Apply for a job
    @Transactional
    public Application apply(Long studentId, Long jobId) {

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Job not found."));

        if (Boolean.FALSE.equals(job.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This job is no longer accepting applications.");
        }

        if (job.getApplicationDeadline() != null
                && job.getApplicationDeadline().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The application deadline for this job has passed.");
        }

        if (applicationRepository.existsByStudentIdAndJobId(
                studentId, jobId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already applied for this job.");
        }

        Application application = new Application();
        application.setStudentId(studentId);
        application.setJobId(jobId);

        try {
            Application saved = applicationRepository.save(application);
            recordStatus(saved.getId(), saved.getStatus());
            return saved;
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already applied for this job.");
        }
    }

    @Transactional
    public void deleteForStudent(Long studentId) {
        List<Application> applications = applicationRepository.findByStudentId(studentId);
        for (Application application : applications) {
            historyRepository.deleteByApplicationId(application.getId());
        }
        applicationRepository.deleteByStudentId(studentId);
    }

    @Transactional
    public void deleteForJob(Long jobId) {
        List<Application> applications = applicationRepository.findByJobId(jobId);
        for (Application application : applications) {
            historyRepository.deleteByApplicationId(application.getId());
        }
        applicationRepository.deleteByJobId(jobId);
    }

    // Get applications of a particular student
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getStudentApplications(Long studentId) {
        return getStudentApplications(studentId, null, null);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getStudentApplications(
            Long studentId,
            String keyword,
            String status) {

        String normalizedStatus = normalizeFilterStatus(status);
        String needle = normalizeKeyword(keyword);

        return applicationRepository.findByStudentId(studentId).stream()
                .map(this::convertToResponse)
                .filter(response -> matchesFilter(response, needle, normalizedStatus, false))
                .toList();
    }

    // Get all applications for Admin
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAllApplications() {
        return getAllApplications(null, null);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAllApplications(
            String keyword,
            String status) {

        String normalizedStatus = normalizeFilterStatus(status);
        String needle = normalizeKeyword(keyword);

        return applicationRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .filter(response -> matchesFilter(response, needle, normalizedStatus, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getApplicationById(Long id, String email, boolean isAdmin) {
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Application not found."));

        if (!isAdmin) {
            Student student = studentRepository.findByEmail(email)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Student not found"));
            if (!student.getId().equals(application.getStudentId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only view your own applications.");
            }
        }

        return convertToResponse(application);
    }

    private boolean matchesFilter(
            ApplicationResponse response,
            String needle,
            String statusFilter,
            boolean includeStudentFields) {
        if (statusFilter != null && !statusFilter.equalsIgnoreCase(response.getStatus())) {
            return false;
        }
        if (needle == null) {
            return true;
        }
        boolean jobMatch = containsIgnoreCase(response.getJobTitle(), needle)
                || containsIgnoreCase(response.getCompanyName(), needle)
                || containsIgnoreCase(response.getLocation(), needle);
        if (jobMatch) {
            return true;
        }
        if (!includeStudentFields) {
            return false;
        }
        return containsIgnoreCase(response.getStudentName(), needle)
                || containsIgnoreCase(response.getStudentEmail(), needle)
                || containsIgnoreCase(response.getDepartment(), needle);
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeFilterStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid application status.");
        }
        return normalized;
    }

    // Convert Application entity into response DTO
    private ApplicationResponse convertToResponse(
            Application application) {

        // Fetch Job
        Job job = jobRepository.findById(application.getJobId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Job not found for application."));

        // Fetch Student
        Student student = studentRepository
                .findById(application.getStudentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found for application."));

        // Fetch Company
        String companyName = job.getCompany() != null
                ? job.getCompany().getName()
                : "Not specified";

        ApplicationResponse response = new ApplicationResponse(
                application.getId(),

                student.getId(),
                student.getName(),
                student.getEmail(),
                student.getDepartment(),
                student.getCgpa(),

                job.getId(),
                job.getTitle(),
                companyName,
                job.getLocation(),

                application.getStatus(),
                application.getAppliedAt());
        response.setStatusHistory(loadHistory(application));
        return response;
    }

    private List<ApplicationStatusEventDTO> loadHistory(Application application) {
        List<ApplicationStatusEventDTO> events = historyRepository
                .findByApplicationIdOrderByChangedAtAscIdAsc(application.getId())
                .stream()
                .map(event -> new ApplicationStatusEventDTO(event.getStatus(), event.getChangedAt()))
                .toList();

        if (!events.isEmpty()) {
            return events;
        }

        String status = application.getStatus() == null ? "APPLIED" : application.getStatus();
        return List.of(new ApplicationStatusEventDTO(status, application.getAppliedAt()));
    }

    private void recordStatus(Long applicationId, String status) {
        ApplicationStatusHistory event = new ApplicationStatusHistory();
        event.setApplicationId(applicationId);
        event.setStatus(status);
        event.setChangedAt(LocalDateTime.now());
        historyRepository.save(event);
    }

    // Update application status
    @Transactional
    public ApplicationResponse updateApplicationStatus(
            Long applicationId, String newStatus) {

        Application application = applicationRepository
                .findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Application not found."));

        if (newStatus == null || newStatus.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Application status cannot be empty.");
        }

        String status = newStatus.toUpperCase(Locale.ROOT).trim();

        if (!ALLOWED_STATUSES.contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid application status.");
        }

        String currentStatus = application.getStatus() == null
                ? "APPLIED"
                : application.getStatus().toUpperCase(Locale.ROOT).trim();

        if (status.equals(currentStatus)) {
            return convertToResponse(application);
        }

        List<String> allowedNext = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, List.of());
        if (!allowedNext.contains(status)) {
            String message = allowedNext.isEmpty()
                    ? "Cannot change status from " + currentStatus + " because it is final."
                    : "Invalid status transition from " + currentStatus + " to " + status
                            + ". Allowed: " + String.join(", ", allowedNext) + ".";
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }

        application.setStatus(status);

        Application updatedApplication = applicationRepository.save(application);
        recordStatus(updatedApplication.getId(), status);

        return convertToResponse(updatedApplication);
    }
}
