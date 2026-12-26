package com.aiswarya.placementportal.dto;

public class AdminDashboardDTO {

    private long totalStudents;
    private long totalCompanies;
    private long totalJobs;
    private long totalApplications;
    private long shortlisted;
    private long selected;
    private long rejected;

    public AdminDashboardDTO(
            long totalStudents,
            long totalCompanies,
            long totalJobs,
            long totalApplications,
            long shortlisted,
            long selected,
            long rejected) {

        this.totalStudents = totalStudents;
        this.totalCompanies = totalCompanies;
        this.totalJobs = totalJobs;
        this.totalApplications = totalApplications;
        this.shortlisted = shortlisted;
        this.selected = selected;
        this.rejected = rejected;
    }

    public long getTotalStudents() {
        return totalStudents;
    }

    public long getTotalCompanies() {
        return totalCompanies;
    }

    public long getTotalJobs() {
        return totalJobs;
    }

    public long getTotalApplications() {
        return totalApplications;
    }

    public long getShortlisted() {
        return shortlisted;
    }

    public long getSelected() {
        return selected;
    }

    public long getRejected() {
        return rejected;
    }
}