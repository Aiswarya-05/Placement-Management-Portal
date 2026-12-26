package com.aiswarya.placementportal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.aiswarya.placementportal.entity.Application;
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
class DashboardAndProfileTests {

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
    private String studentToken;
    private Student studentA;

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

        User userA = new User();
        userA.setName("Ananya");
        userA.setEmail("ananya@example.com");
        userA.setPassword(passwordEncoder.encode("Password123"));
        userA.setRole("STUDENT");
        userA = userRepository.save(userA);
        studentToken = jwtService.generateToken(userA);

        studentA = new Student();
        studentA.setName("Ananya");
        studentA.setEmail("ananya@example.com");
        studentA.setDepartment("CSE");
        studentA.setCgpa(8.5);
        studentA = studentRepository.save(studentA);
    }

    @Test
    void studentProfileViewUpdateAndValidation() throws Exception {
        // View own profile
        mockMvc.perform(get("/api/students/profile")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ananya"))
                .andExpect(jsonPath("$.email").value("ananya@example.com"))
                .andExpect(jsonPath("$.department").value("CSE"))
                .andExpect(jsonPath("$.cgpa").value(8.5))
                .andExpect(jsonPath("$.password").doesNotExist());

        // Update profile syncs users.name
        mockMvc.perform(put("/api/students/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ananya Rao",
                                  "department": "IT",
                                  "cgpa": 9.2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ananya Rao"))
                .andExpect(jsonPath("$.department").value("IT"))
                .andExpect(jsonPath("$.cgpa").value(9.2));

        assertThat(userRepository.findByEmail("ananya@example.com").orElseThrow().getName())
                .isEqualTo("Ananya Rao");

        // Invalid CGPA -> 400
        mockMvc.perform(put("/api/students/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ananya Rao",
                                  "department": "IT",
                                  "cgpa": 11.0
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Admin cannot access student-only profile endpoint -> 403
        mockMvc.perform(get("/api/students/profile")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAndStudentDashboardStatisticsAccuracy() throws Exception {
        Student studentB = new Student();
        studentB.setName("Karthik");
        studentB.setEmail("karthik@example.com");
        studentB.setDepartment("ECE");
        studentB.setCgpa(7.8);
        studentB = studentRepository.save(studentB);

        Company c1 = new Company();
        c1.setName("Alpha Tech");
        c1.setLocation("Bengaluru");
        c1.setWebsite("https://alpha.example.com");
        c1 = companyRepository.save(c1);

        Company c2 = new Company();
        c2.setName("Beta Systems");
        c2.setLocation("Chennai");
        c2.setWebsite("https://beta.example.com");
        c2 = companyRepository.save(c2);

        Job j1 = saveJob("Dev 1", c1);
        Job j2 = saveJob("Dev 2", c1);
        Job j3 = saveJob("Dev 3", c2);

        saveApplication(studentA.getId(), j1.getId(), "UNDER_REVIEW");
        saveApplication(studentA.getId(), j2.getId(), "SHORTLISTED");
        saveApplication(studentA.getId(), j3.getId(), "SELECTED");
        saveApplication(studentB.getId(), j1.getId(), "REJECTED");

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(2))
                .andExpect(jsonPath("$.totalCompanies").value(2))
                .andExpect(jsonPath("$.totalJobs").value(3))
                .andExpect(jsonPath("$.totalApplications").value(4))
                .andExpect(jsonPath("$.shortlisted").value(1))
                .andExpect(jsonPath("$.selected").value(1))
                .andExpect(jsonPath("$.rejected").value(1));

        mockMvc.perform(get("/api/students/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Ananya"))
                .andExpect(jsonPath("$.totalJobs").value(3))
                .andExpect(jsonPath("$.totalApplications").value(3))
                .andExpect(jsonPath("$.underReview").value(1))
                .andExpect(jsonPath("$.shortlisted").value(1))
                .andExpect(jsonPath("$.selected").value(1))
                .andExpect(jsonPath("$.rejected").value(0));
    }

    @Test
    void authEdgeCasesAndCorsPreflight() throws Exception {
        // Invalid email format on register -> 400
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bad Email",
                                  "email": "not-an-email",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Empty login payload -> 400
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "",
                                  "password": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Attempt to self-assign ADMIN role during public registration -> forced to STUDENT
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Escalation Attempt",
                                  "email": "escalate@example.com",
                                  "password": "Password123",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isOk());

        assertThat(userRepository.findByEmail("escalate@example.com").orElseThrow().getRole())
                .isEqualTo("STUDENT");

        // CORS preflight from Vite dev server origin
        mockMvc.perform(options("/api/jobs")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    private Job saveJob(String title, Company company) {
        Job job = new Job();
        job.setTitle(title);
        job.setLocation("Bengaluru");
        job.setJobType("Full-time");
        job.setSalary(800000.0);
        job.setActive(true);
        job.setCompany(company);
        return jobRepository.save(job);
    }

    private void saveApplication(Long studentId, Long jobId, String status) {
        Application app = new Application();
        app.setStudentId(studentId);
        app.setJobId(jobId);
        app = applicationRepository.save(app);
        app.setStatus(status);
        applicationRepository.save(app);
    }
}
