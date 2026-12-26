
package com.aiswarya.placementportal.controller;

import com.aiswarya.placementportal.dto.JobDTO;
import com.aiswarya.placementportal.dto.JobRequestDTO;
import com.aiswarya.placementportal.entity.Company;
import com.aiswarya.placementportal.entity.Job;
import com.aiswarya.placementportal.repository.ApplicationRepository;
import com.aiswarya.placementportal.repository.CompanyRepository;
import com.aiswarya.placementportal.repository.JobRepository;

import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;

    public JobController(JobRepository jobRepository,
            CompanyRepository companyRepository,
            ApplicationRepository applicationRepository) {
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
    }

    private JobDTO convertToDTO(Job job) {
        Long companyId = job.getCompany() == null ? null : job.getCompany().getId();
        String companyName = job.getCompany() == null ? null : job.getCompany().getName();
        return new JobDTO(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getLocation(),
                job.getJobType(),
                job.getSalary(),
                job.getEligibility(),
                job.getRequiredSkills(),
                job.getApplicationDeadline(),
                job.getActive(),
                companyId,
                companyName);
    }

    private void applyFields(Job job, JobRequestDTO request, Company company) {
        job.setTitle(request.getTitle().trim());
        job.setDescription(blankToNull(request.getDescription()));
        job.setLocation(request.getLocation().trim());
        job.setJobType(request.getJobType().trim());
        job.setSalary(request.getSalary());
        job.setEligibility(blankToNull(request.getEligibility()));
        job.setRequiredSkills(blankToNull(request.getRequiredSkills()));
        job.setApplicationDeadline(request.getApplicationDeadline());
        if (request.getActive() != null) {
            job.setActive(request.getActive());
        } else if (job.getId() == null) {
            job.setActive(Boolean.TRUE);
        }
        job.setCompany(company);
    }

    @PostMapping
    public JobDTO addJob(@Valid @RequestBody JobRequestDTO request) {

        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Company not found"));

        Job job = new Job();
        applyFields(job, request, company);

        Job savedJob = jobRepository.save(job);

        return convertToDTO(savedJob);
    }

    @GetMapping
    public List<JobDTO> getAllJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String eligibility,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Double minSalary,
            @RequestParam(required = false) Double maxSalary,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deadlineBefore,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String sortBy) {

        if (minSalary != null && maxSalary != null && minSalary > maxSalary) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum salary cannot exceed maximum salary");
        }

        Sort sort = resolveSort(sortBy);

        return jobRepository.search(
                blankToNull(keyword),
                blankToNull(skill),
                blankToNull(eligibility),
                blankToNull(location),
                blankToNull(jobType),
                companyId,
                minSalary,
                maxSalary,
                deadlineBefore,
                active,
                sort)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.by(Sort.Direction.ASC, "id");
        }
        return switch (sortBy.trim().toLowerCase(Locale.ROOT)) {
            case "newest" -> Sort.by(Sort.Direction.DESC, "id");
            case "deadline" -> Sort.by(
                    Sort.Order.asc("applicationDeadline").nullsLast(),
                    Sort.Order.asc("id"));
            case "salary_desc" -> Sort.by(
                    Sort.Order.desc("salary").nullsLast(),
                    Sort.Order.asc("id"));
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort option. Allowed: newest, deadline, salary_desc");
        };
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    @GetMapping("/{id}")
    public JobDTO getJobById(@PathVariable Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Job not found"));

        return convertToDTO(job);
    }

    @PutMapping("/{id}")
    public JobDTO updateJob(
            @PathVariable Long id,
            @Valid @RequestBody JobRequestDTO request) {

        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Job not found"));

        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Company not found"));

        applyFields(job, request, company);

        Job savedJob = jobRepository.save(job);

        return convertToDTO(savedJob);
    }

    @DeleteMapping("/{id}")
    public String deleteJob(@PathVariable Long id) {
        if (!jobRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found");
        }
        if (applicationRepository.existsByJobId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete this job because student applications exist. Mark it inactive instead.");
        }
        jobRepository.deleteById(id);
        return "Job deleted successfully";
    }
}
