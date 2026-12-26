package com.aiswarya.placementportal.service;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.aiswarya.placementportal.dto.StudentDTO;
import com.aiswarya.placementportal.dto.StudentWriteRequest;
import com.aiswarya.placementportal.entity.Student;
import com.aiswarya.placementportal.entity.User;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.repository.UserRepository;

@Service
public class StudentAccountService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationService applicationService;

    public StudentAccountService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            ApplicationService applicationService) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.applicationService = applicationService;
    }

    @Transactional(readOnly = true)
    public List<StudentDTO> list() {
        return studentRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<StudentDTO> search(String keyword, String department, Double minCgpa) {
        if (minCgpa != null && (minCgpa < 0.0 || minCgpa > 10.0)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum CGPA must be between 0 and 10");
        }
        return studentRepository.search(
                blankToNull(keyword),
                blankToNull(department),
                minCgpa)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentDTO get(Long id) {
        return toDto(findStudent(id));
    }

    @Transactional
    public StudentDTO create(StudentWriteRequest request) {
        String name = request.getName().trim();
        String email = normalizeEmail(request.getEmail());
        validatePassword(request.getPassword(), true);

        if (userRepository.existsByEmailIgnoreCase(email) || studentRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("STUDENT");
        userRepository.save(user);

        Student student = new Student();
        student.setName(name);
        student.setEmail(email);
        student.setDepartment(normalizeDepartment(request.getDepartment()));
        student.setCgpa(request.getCgpa());
        return toDto(studentRepository.save(student));
    }

    @Transactional
    public StudentDTO update(Long id, StudentWriteRequest request) {
        Student student = findStudent(id);
        String name = request.getName().trim();
        String email = normalizeEmail(request.getEmail());
        String previousEmail = student.getEmail();
        boolean emailChanged = previousEmail == null || !previousEmail.equalsIgnoreCase(email);

        if (emailChanged && (studentRepository.existsByEmailIgnoreCase(email) || userRepository.existsByEmailIgnoreCase(email))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        User user = previousEmail == null ? null : userRepository.findByEmailIgnoreCase(previousEmail).orElse(null);
        if (user == null) {
            validatePassword(request.getPassword(), true);
            user = new User();
            user.setRole("STUDENT");
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        } else if (request.getPassword() != null && !request.getPassword().isBlank()) {
            validatePassword(request.getPassword(), true);
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        user.setName(name);
        user.setEmail(email);
        userRepository.save(user);

        student.setName(name);
        student.setEmail(email);
        student.setDepartment(normalizeDepartment(request.getDepartment()));
        student.setCgpa(request.getCgpa());
        return toDto(studentRepository.save(student));
    }

    @Transactional
    public void delete(Long id) {
        Student student = findStudent(id);
        applicationService.deleteForStudent(student.getId());
        String email = student.getEmail();
        studentRepository.delete(student);
        if (email == null) {
            return;
        }
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            if (!"ADMIN".equals(user.getRole())) {
                userRepository.delete(user);
            }
        });
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private void validatePassword(String password, boolean required) {
        if (password == null || password.isBlank()) {
            if (required) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Password must be between 6 and 100 characters");
            }
            return;
        }
        if (password.length() < 6 || password.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must be between 6 and 100 characters");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            return null;
        }
        return department.trim();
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
