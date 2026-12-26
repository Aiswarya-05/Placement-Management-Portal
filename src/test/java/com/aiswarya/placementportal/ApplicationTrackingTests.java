package com.aiswarya.placementportal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class ApplicationTrackingTests {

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
    private String studentAToken;
    private String studentBToken;
    private Job jobA;
    private Job jobB;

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
        userA.setName("Alice");
        userA.setEmail("alice@example.com");
        userA.setPassword(passwordEncoder.encode("Password123"));
        userA.setRole("STUDENT");
        userA = userRepository.save(userA);
        studentAToken = jwtService.generateToken(userA);

        Student profileA = new Student();
        profileA.setName("Alice");
        profileA.setEmail("alice@example.com");
        profileA.setDepartment("CSE");
        profileA.setCgpa(8.8);
        studentRepository.save(profileA);

        User userB = new User();
        userB.setName("Bob");
        userB.setEmail("bob@example.com");
        userB.setPassword(passwordEncoder.encode("Password123"));
        userB.setRole("STUDENT");
        userB = userRepository.save(userB);
        studentBToken = jwtService.generateToken(userB);

        Student profileB = new Student();
        profileB.setName("Bob");
        profileB.setEmail("bob@example.com");
        profileB.setDepartment("ECE");
        profileB.setCgpa(7.9);
        studentRepository.save(profileB);

        Company acme = new Company();
        acme.setName("Acme Corp");
        acme.setLocation("Bengaluru");
        acme.setWebsite("https://acme.example.com");
        acme = companyRepository.save(acme);

        Company globex = new Company();
        globex.setName("Globex Labs");
        globex.setLocation("Hyderabad");
        globex.setWebsite("https://globex.example.com");
        globex = companyRepository.save(globex);

        jobA = new Job();
        jobA.setTitle("Backend Engineer");
        jobA.setLocation("Bengaluru");
        jobA.setJobType("Full-time");
        jobA.setSalary(1100000.0);
        jobA.setActive(true);
        jobA.setCompany(acme);
        jobA = jobRepository.save(jobA);

        jobB = new Job();
        jobB.setTitle("Data Intern");
        jobB.setLocation("Hyderabad");
        jobB.setJobType("Internship");
        jobB.setSalary(350000.0);
        jobB.setActive(true);
        jobB.setCompany(globex);
        jobB = jobRepository.save(jobB);
    }

    @Test
    void fullApplicationTrackingWorkflowAndTransitions() throws Exception {
        // Alice applies to jobA and jobB
        mockMvc.perform(post("/api/applications/" + jobA.getId())
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"));

        mockMvc.perform(post("/api/applications/" + jobB.getId())
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk());

        // Duplicate apply -> 409
        mockMvc.perform(post("/api/applications/" + jobA.getId())
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isConflict());

        Application appA = applicationRepository.findByStudentId(
                studentRepository.findByEmail("alice@example.com").orElseThrow().getId()).stream()
                .filter(a -> a.getJobId().equals(jobA.getId())).findFirst().orElseThrow();

        // Bob cannot view Alice's application -> 403
        mockMvc.perform(get("/api/applications/" + appA.getId())
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        // Alice can view her own application details with initial history
        mockMvc.perform(get("/api/applications/" + appA.getId())
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value("Backend Engineer"))
                .andExpect(jsonPath("$.statusHistory.length()").value(1))
                .andExpect(jsonPath("$.statusHistory[0].status").value("APPLIED"));

        // Alice cannot change status -> 403
        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SHORTLISTED" }
                                """))
                .andExpect(status().isForbidden());

        // Invalid transition: APPLIED -> SELECTED -> 400
        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SELECTED" }
                                """))
                .andExpect(status().isBadRequest());

        // Blank / invalid status -> 400
        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "   " }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "NOT_REAL" }
                                """))
                .andExpect(status().isBadRequest());

        // Valid progression: APPLIED -> UNDER_REVIEW -> SHORTLISTED -> SELECTED
        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "UNDER_REVIEW" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SHORTLISTED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));

        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SELECTED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SELECTED"))
                .andExpect(jsonPath("$.statusHistory.length()").value(4));

        // Terminal state: SELECTED -> REJECTED -> 400
        mockMvc.perform(put("/api/admin/applications/" + appA.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "REJECTED" }
                                """))
                .andExpect(status().isBadRequest());

        // Student search & status filter
        mockMvc.perform(get("/api/applications/my-applications")
                        .param("keyword", "acme")
                        .param("status", "SELECTED")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(appA.getId()));

        // Admin search by student name & status filter
        mockMvc.perform(get("/api/admin/applications")
                        .param("keyword", "alice")
                        .param("status", "APPLIED")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].jobTitle").value("Data Intern"));

        // Dashboard statistics reflect real state
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(2))
                .andExpect(jsonPath("$.selected").value(1));

        mockMvc.perform(get("/api/students/dashboard")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(2))
                .andExpect(jsonPath("$.selected").value(1));
    }
}
