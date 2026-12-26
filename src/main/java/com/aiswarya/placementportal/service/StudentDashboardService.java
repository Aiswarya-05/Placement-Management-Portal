package com.aiswarya.placementportal.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.aiswarya.placementportal.dto.StudentDashboardDTO;
import com.aiswarya.placementportal.entity.Student;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.repository.JobRepository;
import com.aiswarya.placementportal.repository.ApplicationRepository;

@Service
public class StudentDashboardService {

    private final StudentRepository studentRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;

    public StudentDashboardService(
            StudentRepository studentRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository) {

        this.studentRepository = studentRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
    }

    public StudentDashboardDTO getDashboard(String email) {

        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student not found"));

        Long studentId = student.getId();

        return new StudentDashboardDTO(
                student.getName(),
                jobRepository.count(),
                applicationRepository.countByStudentId(studentId),
                applicationRepository.countByStudentIdAndStatus(
                        studentId, "UNDER_REVIEW"),
                applicationRepository.countByStudentIdAndStatus(
                        studentId, "SHORTLISTED"),
                applicationRepository.countByStudentIdAndStatus(
                        studentId, "SELECTED"),
                applicationRepository.countByStudentIdAndStatus(
                        studentId, "REJECTED"));
    }
}