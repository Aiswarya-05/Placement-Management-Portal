package com.aiswarya.placementportal.service;

import org.springframework.stereotype.Service;

import com.aiswarya.placementportal.dto.AdminDashboardDTO;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.repository.CompanyRepository;
import com.aiswarya.placementportal.repository.JobRepository;
import com.aiswarya.placementportal.repository.ApplicationRepository;

@Service
public class AdminDashboardService {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;

    public AdminDashboardService(
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository) {

        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
    }

    public AdminDashboardDTO getDashboard() {

        return new AdminDashboardDTO(
                studentRepository.count(),
                companyRepository.count(),
                jobRepository.count(),
                applicationRepository.count(),
                applicationRepository.countByStatus("SHORTLISTED"),
                applicationRepository.countByStatus("SELECTED"),
                applicationRepository.countByStatus("REJECTED"));
    }
}