package com.aiswarya.placementportal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.Filter;

import com.aiswarya.placementportal.entity.Application;
import com.aiswarya.placementportal.entity.ApplicationStatusHistory;
import com.aiswarya.placementportal.entity.Company;
import com.aiswarya.placementportal.entity.Job;
import com.aiswarya.placementportal.entity.Student;
import com.aiswarya.placementportal.entity.User;
import com.aiswarya.placementportal.repository.ApplicationRepository;
import com.aiswarya.placementportal.repository.ApplicationStatusHistoryRepository;
import com.aiswarya.placementportal.repository.CompanyRepository;
import com.aiswarya.placementportal.repository.JobRepository;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.repository.UserRepository;
import com.aiswarya.placementportal.service.JwtService;

@SpringBootTest
class AdminStudentControllerTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationStatusHistoryRepository historyRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private String adminToken;

    @BeforeEach
    void setUp() {
        historyRepository.deleteAll();
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        companyRepository.deleteAll();
        studentRepository.deleteAll();
        userRepository.deleteAll();

        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        User admin = new User();
        admin.setName("Admin");
        admin.setEmail("admin@gmail.com");
        admin.setPassword(passwordEncoder.encode("Admin@123"));
        admin.setRole("ADMIN");
        admin = userRepository.save(admin);
        adminToken = jwtService.generateToken(admin);
    }

    @Test
    void createListFilterUpdateAndDeleteStudent() throws Exception {
        // Create student with uppercase email -> should be normalized to lowercase
        MvcResult createResult = mockMvc.perform(post("/api/admin/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Smith",
                                  "email": "Alice.Smith@Example.com",
                                  "department": "CSE",
                                  "cgpa": 8.9,
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Smith"))
                .andExpect(jsonPath("$.email").value("alice.smith@example.com"))
                .andExpect(jsonPath("$.department").value("CSE"))
                .andExpect(jsonPath("$.cgpa").value(8.9))
                .andReturn();

        assertThat(userRepository.existsByEmail("alice.smith@example.com")).isTrue();
        Student created = studentRepository.findByEmail("alice.smith@example.com").orElseThrow();
        User createdUser = userRepository.findByEmail("alice.smith@example.com").orElseThrow();
        assertThat(passwordEncoder.matches("Password123", createdUser.getPassword())).isTrue();

        // Duplicate email (different case) -> 409 Conflict
        mockMvc.perform(post("/api/admin/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Duplicate",
                                  "email": "ALICE.SMITH@example.com",
                                  "department": "ECE",
                                  "cgpa": 7.5,
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isConflict());

        // Add a second student in ECE with lower CGPA
        mockMvc.perform(post("/api/admin/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bob Jones",
                                  "email": "bob@example.com",
                                  "department": "ECE",
                                  "cgpa": 7.2,
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isOk());

        // List all
        mockMvc.perform(get("/api/admin/students")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Filter by keyword
        mockMvc.perform(get("/api/admin/students")
                        .param("keyword", "alice")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("alice.smith@example.com"));

        // Filter by department + minCgpa
        mockMvc.perform(get("/api/admin/students")
                        .param("department", "CSE")
                        .param("minCgpa", "8.5")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Alice Smith"));

        // Invalid minCgpa -> 400
        mockMvc.perform(get("/api/admin/students")
                        .param("minCgpa", "11")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Update student (syncs email & name in users table, keeps password when omitted)
        mockMvc.perform(put("/api/admin/students/" + created.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Updated",
                                  "email": "Alice.Updated@Example.com",
                                  "department": "IT",
                                  "cgpa": 9.1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.email").value("alice.updated@example.com"))
                .andExpect(jsonPath("$.department").value("IT"))
                .andExpect(jsonPath("$.cgpa").value(9.1));

        User updatedUser = userRepository.findByEmail("alice.updated@example.com").orElseThrow();
        assertThat(updatedUser.getName()).isEqualTo("Alice Updated");
        assertThat(passwordEncoder.matches("Password123", updatedUser.getPassword())).isTrue();

        // Create an application + status history for Alice to verify cascade delete
        Company company = new Company();
        company.setName("Acme");
        company.setLocation("Bengaluru");
        company.setWebsite("https://acme.example");
        company = companyRepository.save(company);

        Job job = new Job();
        job.setTitle("Software Engineer");
        job.setLocation("Bengaluru");
        job.setJobType("Full-time");
        job.setSalary(1000000.0);
        job.setCompany(company);
        job = jobRepository.save(job);

        Application app = new Application();
        app.setStudentId(created.getId());
        app.setJobId(job.getId());
        app = applicationRepository.save(app);

        ApplicationStatusHistory event = new ApplicationStatusHistory();
        event.setApplicationId(app.getId());
        event.setStatus("APPLIED");
        event.setChangedAt(LocalDateTime.now());
        historyRepository.save(event);

        // Delete student -> removes student, user, application, and status history
        mockMvc.perform(delete("/api/admin/students/" + created.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        assertThat(studentRepository.existsById(created.getId())).isFalse();
        assertThat(userRepository.existsByEmail("alice.updated@example.com")).isFalse();
        assertThat(applicationRepository.findByStudentId(created.getId())).isEmpty();
        assertThat(historyRepository.findByApplicationIdOrderByChangedAtAscIdAsc(app.getId())).isEmpty();
        assertThat(createResult.getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void validationAndAuthorizationChecks() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/students"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));

        // Student role -> 403
        User studentUser = new User();
        studentUser.setName("Student");
        studentUser.setEmail("student@example.com");
        studentUser.setPassword(passwordEncoder.encode("Password123"));
        studentUser.setRole("STUDENT");
        studentUser = userRepository.save(studentUser);
        String studentToken = jwtService.generateToken(studentUser);

        mockMvc.perform(get("/api/admin/students")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        // Invalid CGPA -> 400
        mockMvc.perform(post("/api/admin/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bad CGPA",
                                  "email": "bad@example.com",
                                  "department": "CSE",
                                  "cgpa": 12.0,
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Missing password on create -> 400
        mockMvc.perform(post("/api/admin/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "No Pass",
                                  "email": "nopass@example.com",
                                  "department": "CSE",
                                  "cgpa": 8.0
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Missing ID -> 404
        mockMvc.perform(get("/api/admin/students/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/admin/students/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}
