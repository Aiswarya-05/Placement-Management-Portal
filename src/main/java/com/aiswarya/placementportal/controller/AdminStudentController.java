package com.aiswarya.placementportal.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aiswarya.placementportal.dto.StudentDTO;
import com.aiswarya.placementportal.dto.StudentWriteRequest;
import com.aiswarya.placementportal.service.StudentAccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/students")
public class AdminStudentController {

    private final StudentAccountService studentAccountService;

    public AdminStudentController(StudentAccountService studentAccountService) {
        this.studentAccountService = studentAccountService;
    }

    @GetMapping
    public List<StudentDTO> getAllStudents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Double minCgpa) {
        return studentAccountService.search(keyword, department, minCgpa);
    }

    @GetMapping("/{id}")
    public StudentDTO getStudentById(@PathVariable Long id) {
        return studentAccountService.get(id);
    }

    @PostMapping
    public StudentDTO addStudent(@Valid @RequestBody StudentWriteRequest request) {
        return studentAccountService.create(request);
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
}
