package com.aiswarya.placementportal.dto;

public class StudentDashboardDTO {

    private String studentName;
    private long totalJobs;
    private long totalApplications;
    private long underReview;
    private long shortlisted;
    private long selected;
    private long rejected;

    public StudentDashboardDTO(
            String studentName,
            long totalJobs,
            long totalApplications,
            long underReview,
            long shortlisted,
            long selected,
            long rejected) {

        this.studentName = studentName;
        this.totalJobs = totalJobs;
        this.totalApplications = totalApplications;
        this.underReview = underReview;
        this.shortlisted = shortlisted;
        this.selected = selected;
        this.rejected = rejected;
    }

    public String getStudentName() {
        return studentName;
    }

    public long getTotalJobs() {
        return totalJobs;
    }

    public long getTotalApplications() {
        return totalApplications;
    }

    public long getUnderReview() {
        return underReview;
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