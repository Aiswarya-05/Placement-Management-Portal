package com.aiswarya.placementportal.dto;

import java.time.LocalDate;

public class JobDTO {
    private Long id;
    private String title;
    private String description;
    private String location;
    private String jobType;
    private Double salary;
    private String eligibility;
    private String requiredSkills;
    private LocalDate applicationDeadline;
    private Boolean active;
    private Long companyId;
    private String companyName;

    public JobDTO() {
    }

    public JobDTO(Long id, String title, String description,
            String location, String jobType, Double salary,
            Long companyId, String companyName) {
        this(id, title, description, location, jobType, salary, null, null, null, Boolean.TRUE, companyId, companyName);
    }

    public JobDTO(Long id, String title, String description,
            String location, String jobType, Double salary,
            String eligibility, String requiredSkills,
            LocalDate applicationDeadline, Boolean active,
            Long companyId, String companyName) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.location = location;
        this.jobType = jobType;
        this.salary = salary;
        this.eligibility = eligibility;
        this.requiredSkills = requiredSkills;
        this.applicationDeadline = applicationDeadline;
        this.active = active;
        this.companyId = companyId;
        this.companyName = companyName;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getJobType() {
        return jobType;
    }

    public Double getSalary() {
        return salary;
    }

    public String getEligibility() {
        return eligibility;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public LocalDate getApplicationDeadline() {
        return applicationDeadline;
    }

    public Boolean getActive() {
        return active;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

}
