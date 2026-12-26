package com.aiswarya.placementportal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

import com.aiswarya.placementportal.entity.Company;
import com.aiswarya.placementportal.entity.Job;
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
class CompanyControllerTests {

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
    }

    @Test
    void createListFilterViewUpdateAndDeleteCompany() throws Exception {
        // Add first company
        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Acme Corp",
                                  "location": "Bengaluru",
                                  "website": "https://acme.example.com",
                                  "description": "Cloud engineering company"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Corp"))
                .andExpect(jsonPath("$.location").value("Bengaluru"))
                .andExpect(jsonPath("$.website").value("https://acme.example.com"));

        Company acme = companyRepository.findAll().get(0);

        // Add second company
        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Globex Labs",
                                  "location": "Hyderabad",
                                  "website": "https://globex.example.com",
                                  "description": "   "
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").doesNotExist());

        // List all
        mockMvc.perform(get("/api/companies")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Filter by keyword
        mockMvc.perform(get("/api/companies")
                        .param("keyword", "cloud")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Acme Corp"));

        // Filter by location
        mockMvc.perform(get("/api/companies")
                        .param("location", "hyder")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Globex Labs"));

        // View single company
        mockMvc.perform(get("/api/companies/" + acme.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(acme.getId()))
                .andExpect(jsonPath("$.name").value("Acme Corp"));

        // Update company
        mockMvc.perform(put("/api/companies/" + acme.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Acme Technologies",
                                  "location": "Pune",
                                  "website": "https://acmetech.example.com",
                                  "description": "Updated description"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Technologies"))
                .andExpect(jsonPath("$.location").value("Pune"));

        // Prevent delete while a job references the company -> 409 Conflict
        Job job = new Job();
        job.setTitle("Backend Developer");
        job.setLocation("Pune");
        job.setJobType("Full-time");
        job.setSalary(900000.0);
        job.setCompany(acme);
        job = jobRepository.save(job);

        mockMvc.perform(delete("/api/companies/" + acme.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Remove job, then delete succeeds
        jobRepository.delete(job);
        mockMvc.perform(delete("/api/companies/" + acme.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        assertThat(companyRepository.existsById(acme.getId())).isFalse();
    }

    @Test
    void validationAndAuthorizationChecks() throws Exception {
        Company existing = new Company();
        existing.setName("Safe Corp");
        existing.setLocation("Chennai");
        existing.setWebsite("https://safe.example.com");
        existing = companyRepository.save(existing);

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/companies"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));

        // Student can view companies
        mockMvc.perform(get("/api/companies")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Student cannot create, update, or delete -> 403
        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Unauthorized Corp",
                                  "location": "Delhi",
                                  "website": "https://nope.example.com"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        mockMvc.perform(put("/api/companies/" + existing.getId())
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Hacked",
                                  "location": "Delhi",
                                  "website": "https://nope.example.com"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/companies/" + existing.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Invalid website URL -> 400
        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bad URL Corp",
                                  "location": "Mumbai",
                                  "website": "not-a-url"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Blank name -> 400
        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  ",
                                  "location": "Mumbai",
                                  "website": "https://valid.example.com"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Missing ID -> 404
        mockMvc.perform(get("/api/companies/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/companies/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}
