package com.aiswarya.placementportal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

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

import jakarta.servlet.Filter;

@SpringBootTest
class StudentJobSearchTests {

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
    private String studentToken;
    private String adminToken;
    private Job javaJob;
    private Job reactJob;
    private Job inactiveJob;
    private Job expiredJob;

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

        User student = new User();
        student.setName("Student");
        student.setEmail("student@example.com");
        student.setPassword(passwordEncoder.encode("Password123"));
        student.setRole("STUDENT");
        student = userRepository.save(student);
        studentToken = jwtService.generateToken(student);

        Student profile = new Student();
        profile.setName("Student");
        profile.setEmail("student@example.com");
        profile.setDepartment("CSE");
        profile.setCgpa(8.4);
        studentRepository.save(profile);

        Company acme = new Company();
        acme.setName("Acme Corp");
        acme.setLocation("Bengaluru");
        acme.setWebsite("https://acme.example.com");
        acme = companyRepository.save(acme);

        Company globex = new Company();
        globex.setName("Globex Systems");
        globex.setLocation("Hyderabad");
        globex.setWebsite("https://globex.example.com");
        globex = companyRepository.save(globex);

        javaJob = new Job();
        javaJob.setTitle("Java Backend Developer");
        javaJob.setDescription("Spring Boot microservices");
        javaJob.setLocation("Bengaluru");
        javaJob.setJobType("Full-time");
        javaJob.setSalary(1200000.0);
        javaJob.setEligibility("CGPA >= 7.5, CSE/IT");
        javaJob.setRequiredSkills("Java 21, Spring Boot, MySQL");
        javaJob.setApplicationDeadline(LocalDate.now().plusDays(20));
        javaJob.setActive(true);
        javaJob.setCompany(acme);
        javaJob = jobRepository.save(javaJob);

        reactJob = new Job();
        reactJob.setTitle("Frontend Intern");
        reactJob.setDescription("Build dashboards");
        reactJob.setLocation("Hyderabad");
        reactJob.setJobType("Internship");
        reactJob.setSalary(400000.0);
        reactJob.setEligibility("Final year students");
        reactJob.setRequiredSkills("React, Vite, CSS");
        reactJob.setApplicationDeadline(LocalDate.now().plusDays(5));
        reactJob.setActive(true);
        reactJob.setCompany(globex);
        reactJob = jobRepository.save(reactJob);

        inactiveJob = new Job();
        inactiveJob.setTitle("Closed QA Role");
        inactiveJob.setLocation("Pune");
        inactiveJob.setJobType("Full-time");
        inactiveJob.setSalary(600000.0);
        inactiveJob.setActive(false);
        inactiveJob.setCompany(acme);
        inactiveJob = jobRepository.save(inactiveJob);

        expiredJob = new Job();
        expiredJob.setTitle("Expired Data Analyst");
        expiredJob.setLocation("Chennai");
        expiredJob.setJobType("Full-time");
        expiredJob.setSalary(800000.0);
        expiredJob.setApplicationDeadline(LocalDate.now().minusDays(2));
        expiredJob.setActive(true);
        expiredJob.setCompany(globex);
        expiredJob = jobRepository.save(expiredJob);
    }

    @Test
    void searchFilterAndSortJobs() throws Exception {
        // Search by title
        mockMvc.perform(get("/api/jobs")
                        .param("keyword", "backend")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(javaJob.getId()));

        // Search by company name
        mockMvc.perform(get("/api/jobs")
                        .param("keyword", "globex")
                        .param("active", "true")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Filter by skill
        mockMvc.perform(get("/api/jobs")
                        .param("skill", "react")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(reactJob.getId()));

        // Filter by salary range
        mockMvc.perform(get("/api/jobs")
                        .param("minSalary", "500000")
                        .param("maxSalary", "900000")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Invalid salary range -> 400
        mockMvc.perform(get("/api/jobs")
                        .param("minSalary", "1000000")
                        .param("maxSalary", "500000")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        // Filter by eligibility
        mockMvc.perform(get("/api/jobs")
                        .param("eligibility", "cse")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(javaJob.getId()));

        // Filter by deadlineBefore
        mockMvc.perform(get("/api/jobs")
                        .param("deadlineBefore", LocalDate.now().plusDays(7).toString())
                        .param("active", "true")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Sort by newest (highest ID first)
        mockMvc.perform(get("/api/jobs")
                        .param("sortBy", "newest")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(expiredJob.getId()));

        // Sort by deadline (soonest first, nulls last)
        mockMvc.perform(get("/api/jobs")
                        .param("sortBy", "deadline")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(expiredJob.getId()))
                .andExpect(jsonPath("$[1].id").value(reactJob.getId()))
                .andExpect(jsonPath("$[2].id").value(javaJob.getId()))
                .andExpect(jsonPath("$[3].id").value(inactiveJob.getId()));

        // Invalid sort option -> 400
        mockMvc.perform(get("/api/jobs")
                        .param("sortBy", "unknown")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        // Job details
        mockMvc.perform(get("/api/jobs/" + javaJob.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requiredSkills").value("Java 21, Spring Boot, MySQL"));
    }

    @Test
    void applicationRulesAndPermissions() throws Exception {
        // Active job before deadline -> apply succeeds
        mockMvc.perform(post("/api/applications/" + javaJob.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"));

        // Duplicate application -> 409 Conflict
        mockMvc.perform(post("/api/applications/" + javaJob.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict());

        // Inactive job -> 400 Bad Request
        mockMvc.perform(post("/api/applications/" + inactiveJob.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        // Past deadline -> 400 Bad Request
        mockMvc.perform(post("/api/applications/" + expiredJob.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        // Admin cannot call student-only apply endpoint -> 403 Forbidden
        mockMvc.perform(post("/api/applications/" + reactJob.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }
}
