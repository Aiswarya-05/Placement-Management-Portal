package com.aiswarya.placementportal.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.aiswarya.placementportal.dto.StudentDTO;
import com.aiswarya.placementportal.dto.StudentDashboardDTO;
import com.aiswarya.placementportal.dto.StudentProfileUpdateDTO;
import com.aiswarya.placementportal.dto.StudentWriteRequest;
import com.aiswarya.placementportal.entity.Student;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.repository.UserRepository;
import com.aiswarya.placementportal.service.StudentAccountService;
import com.aiswarya.placementportal.service.StudentDashboardService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final StudentDashboardService dashboardService;
    private final StudentAccountService studentAccountService;

    public StudentController(
            StudentRepository studentRepository,
            UserRepository userRepository,
            StudentDashboardService dashboardService,
            StudentAccountService studentAccountService) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.dashboardService = dashboardService;
        this.studentAccountService = studentAccountService;
    }

    @GetMapping("/dashboard")
    public StudentDashboardDTO getDashboard(Authentication authentication) {
        return dashboardService.getDashboard(authentication.getName());
    }

    @GetMapping("/profile")
    public StudentDTO getMyProfile(Authentication authentication) {
        Student student = studentRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        return toDto(student);
    }

    @PutMapping("/profile")
    @Transactional
    public StudentDTO updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody StudentProfileUpdateDTO updatedProfile) {

        String email = authentication.getName();

        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        String name = updatedProfile.getName().trim();
        String department = updatedProfile.getDepartment() == null
                ? null
                : updatedProfile.getDepartment().trim();

        student.setName(name);
        student.setDepartment(department == null || department.isEmpty() ? null : department);
        student.setCgpa(updatedProfile.getCgpa());

        userRepository.findByEmail(email).ifPresent(user -> {
            user.setName(name);
            userRepository.save(user);
        });

        return toDto(studentRepository.save(student));
    }

    @PostMapping
    public StudentDTO addStudent(@Valid @RequestBody StudentWriteRequest request) {
        return studentAccountService.create(request);
    }

    @GetMapping
    public List<StudentDTO> getAllStudents() {
        return studentAccountService.list();
    }

    @GetMapping("/{id}")
    public StudentDTO getStudentById(@PathVariable Long id) {
        return studentAccountService.get(id);
    }

    @PutMapping("/{id}")
    public StudentDTO updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentWriteRequest request) {
        return studentAccountService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public String deleteStudent(@PathVariable Long id) {
        studentAccountService.delete(id);
        return "Student deleted successfully";
    }

    private StudentDTO toDto(Student student) {
        return new StudentDTO(
                student.getId(),
                student.getName(),
                student.getEmail(),
                student.getDepartment(),
                student.getCgpa());
    }
}
