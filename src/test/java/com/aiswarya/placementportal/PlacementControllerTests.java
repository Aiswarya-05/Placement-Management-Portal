package com.aiswarya.placementportal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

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

import com.aiswarya.placementportal.entity.Placement;
import com.aiswarya.placementportal.entity.User;
import com.aiswarya.placementportal.repository.ApplicationRepository;
import com.aiswarya.placementportal.repository.ApplicationStatusHistoryRepository;
import com.aiswarya.placementportal.repository.CompanyRepository;
import com.aiswarya.placementportal.repository.JobRepository;
import com.aiswarya.placementportal.repository.PlacementRepository;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.repository.UserRepository;
import com.aiswarya.placementportal.service.JwtService;

import jakarta.servlet.Filter;

@SpringBootTest
class PlacementControllerTests {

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
    private PlacementRepository placementRepository;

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

    @BeforeEach
    void setUp() {
        historyRepository.deleteAll();
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        companyRepository.deleteAll();
        placementRepository.deleteAll();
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
    }

    @Test
    void createListFilterViewUpdateAndDeletePlacement() throws Exception {
        LocalDate driveDate = LocalDate.now().plusDays(20);
        LocalDate deadline = LocalDate.now().plusDays(10);

        // Create active upcoming drive
        mockMvc.perform(post("/api/placements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "TechNova",
                                  "jobRole": "Graduate Trainee Engineer",
                                  "location": "Bengaluru",
                                  "salary": 650000,
                                  "eligibility": "CGPA >= 7.0",
                                  "requiredSkills": "Java, SQL",
                                  "driveDate": "%s",
                                  "registrationDeadline": "%s",
                                  "description": "Campus recruitment drive"
                                }
                                """.formatted(driveDate, deadline)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UPCOMING"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.driveDate").value(driveDate.toString()))
                .andExpect(jsonPath("$.registrationDeadline").value(deadline.toString()));

        // Create inactive completed drive
        mockMvc.perform(post("/api/placements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "CloudWorks",
                                  "jobRole": "Analyst Drive",
                                  "location": "Pune",
                                  "salary": 500000,
                                  "status": "COMPLETED",
                                  "active": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.active").value(false));

        Placement first = placementRepository.findAll().get(0);
        Placement inactive = placementRepository.findAll().get(1);

        // Admin sees both drives
        mockMvc.perform(get("/api/placements")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Student sees ONLY active drives
        mockMvc.perform(get("/api/placements")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyName").value("TechNova"));

        // Student gets 404 when viewing inactive drive directly
        mockMvc.perform(get("/api/placements/" + inactive.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNotFound());

        // Filter by keyword, status, driveDate
        mockMvc.perform(get("/api/placements")
                        .param("keyword", "java")
                        .param("status", "UPCOMING")
                        .param("driveDate", driveDate.toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].jobRole").value("Graduate Trainee Engineer"));

        // Update drive
        mockMvc.perform(put("/api/placements/" + first.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "TechNova",
                                  "jobRole": "Software Engineer Drive",
                                  "location": "Hyderabad",
                                  "salary": 750000,
                                  "status": "ONGOING",
                                  "active": true,
                                  "driveDate": "%s",
                                  "registrationDeadline": "%s"
                                }
                                """.formatted(driveDate, deadline)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobRole").value("Software Engineer Drive"))
                .andExpect(jsonPath("$.status").value("ONGOING"));

        // Delete drive
        mockMvc.perform(delete("/api/placements/" + inactive.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        assertThat(placementRepository.existsById(inactive.getId())).isFalse();
    }

    @Test
    void validationAndAuthorizationChecks() throws Exception {
        Placement existing = new Placement();
        existing.setCompanyName("Safe Drive");
        existing.setJobRole("Developer");
        existing.setLocation("Chennai");
        existing.setSalary(600000.0);
        existing.setStatus("UPCOMING");
        existing.setActive(true);
        existing = placementRepository.save(existing);

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/placements"))
                .andExpect(status().isUnauthorized());

        // Student cannot create, edit, or delete -> 403
        mockMvc.perform(post("/api/placements")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "Blocked",
                                  "jobRole": "Blocked",
                                  "location": "Delhi",
                                  "salary": 500000
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/placements/" + existing.getId())
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "Blocked",
                                  "jobRole": "Blocked",
                                  "location": "Delhi",
                                  "salary": 500000
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/placements/" + existing.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Registration deadline after drive date -> 400
        LocalDate driveDate = LocalDate.now().plusDays(5);
        LocalDate lateDeadline = LocalDate.now().plusDays(10);
        mockMvc.perform(post("/api/placements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "DateCheck",
                                  "jobRole": "Engineer",
                                  "location": "Mumbai",
                                  "salary": 500000,
                                  "driveDate": "%s",
                                  "registrationDeadline": "%s"
                                }
                                """.formatted(driveDate, lateDeadline)))
                .andExpect(status().isBadRequest());

        // Invalid status -> 400
        mockMvc.perform(post("/api/placements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "StatusCheck",
                                  "jobRole": "Engineer",
                                  "location": "Mumbai",
                                  "salary": 500000,
                                  "status": "INVALID_STATUS"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Missing ID -> 404
        mockMvc.perform(get("/api/placements/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}
