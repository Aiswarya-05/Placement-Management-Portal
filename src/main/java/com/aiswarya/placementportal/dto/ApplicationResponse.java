
package com.aiswarya.placementportal.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ApplicationResponse {

    private Long id;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String department;
    private double cgpa;

    private Long jobId;
    private String jobTitle;
    private String companyName;
    private String location;
    private String status;
    private LocalDateTime appliedAt;
    private List<ApplicationStatusEventDTO> statusHistory = new ArrayList<>();

    public ApplicationResponse(
            Long id,
            Long studentId,
            String studentName,
            String studentEmail,
            String department,
            double cgpa,
            Long jobId,
            String jobTitle,
            String companyName,
            String location,
            String status,
            LocalDateTime appliedAt) {

        this.id = id;
        this.studentId = studentId;
        this.studentName = studentName;
        this.studentEmail = studentEmail;
        this.department = department;
        this.cgpa = cgpa;
        this.jobId = jobId;
        this.jobTitle = jobTitle;
        this.companyName = companyName;
        this.location = location;
        this.status = status;
        this.appliedAt = appliedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public String getDepartment() {
        return department;
    }

    public double getCgpa() {
        return cgpa;
    }

    public Long getJobId() {
        return jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getLocation() {
        return location;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public List<ApplicationStatusEventDTO> getStatusHistory() {
        return statusHistory;
    }

    public void setStatusHistory(List<ApplicationStatusEventDTO> statusHistory) {
        this.statusHistory = statusHistory == null ? new ArrayList<>() : statusHistory;
    }
}
