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
class JobControllerTests {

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
    private Company acme;
    private Company globex;
    private Student studentRecord;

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

        studentRecord = new Student();
        studentRecord.setName("Student");
        studentRecord.setEmail("student@example.com");
        studentRecord.setDepartment("CSE");
        studentRecord.setCgpa(8.5);
        studentRecord = studentRepository.save(studentRecord);

        acme = new Company();
        acme.setName("Acme Corp");
        acme.setLocation("Bengaluru");
        acme.setWebsite("https://acme.example.com");
        acme = companyRepository.save(acme);

        globex = new Company();
        globex.setName("Globex Labs");
        globex.setLocation("Hyderabad");
        globex.setWebsite("https://globex.example.com");
        globex = companyRepository.save(globex);
    }

    @Test
    void createListFilterViewAndUpdateJobs() throws Exception {
        String futureDeadline = LocalDate.now().plusDays(15).toString();

        // Add active job
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java Backend Engineer",
                                  "description": "Build REST APIs",
                                  "location": "Bengaluru",
                                  "jobType": "Full-time",
                                  "salary": 1200000,
                                  "companyId": %d,
                                  "eligibility": "CGPA >= 7.5",
                                  "requiredSkills": "Java, Spring Boot, MySQL",
                                  "applicationDeadline": "%s"
                                }
                                """.formatted(acme.getId(), futureDeadline)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java Backend Engineer"))
                .andExpect(jsonPath("$.companyName").value("Acme Corp"))
                .andExpect(jsonPath("$.eligibility").value("CGPA >= 7.5"))
                .andExpect(jsonPath("$.requiredSkills").value("Java, Spring Boot, MySQL"))
                .andExpect(jsonPath("$.applicationDeadline").value(futureDeadline))
                .andExpect(jsonPath("$.active").value(true));

        // Add inactive internship job
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Frontend Intern",
                                  "description": "React UI work",
                                  "location": "Hyderabad",
                                  "jobType": "Internship",
                                  "salary": 300000,
                                  "companyId": %d,
                                  "requiredSkills": "React, Vite",
                                  "active": false
                                }
                                """.formatted(globex.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        Job backendJob = jobRepository.findAll().get(0);

        // List all
        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Search by title/skills
        mockMvc.perform(get("/api/jobs")
                        .param("keyword", "spring boot")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Java Backend Engineer"));

        // Filter by company, location, jobType, and active
        mockMvc.perform(get("/api/jobs")
                        .param("companyId", String.valueOf(globex.getId()))
                        .param("location", "hyder")
                        .param("jobType", "Internship")
                        .param("active", "false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Frontend Intern"));

        // View single job
        mockMvc.perform(get("/api/jobs/" + backendJob.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyId").value(acme.getId()));

        // Update job to deactivate it
        mockMvc.perform(put("/api/jobs/" + backendJob.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Senior Java Engineer",
                                  "description": "Updated",
                                  "location": "Pune",
                                  "jobType": "Full-time",
                                  "salary": 1500000,
                                  "companyId": %d,
                                  "eligibility": "CGPA >= 8.0",
                                  "requiredSkills": "Java 21, Spring Boot",
                                  "applicationDeadline": "%s",
                                  "active": false
                                }
                                """.formatted(acme.getId(), futureDeadline)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Senior Java Engineer"))
                .andExpect(jsonPath("$.active").value(false));

        // Student cannot apply to inactive job -> 400
        mockMvc.perform(post("/api/applications/" + backendJob.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteScenariosAndExpiredDeadline() throws Exception {
        // Job with an application -> DELETE must return 409 Conflict and keep records
        Job appliedJob = new Job();
        appliedJob.setTitle("Applied Role");
        appliedJob.setLocation("Bengaluru");
        appliedJob.setJobType("Full-time");
        appliedJob.setSalary(800000.0);
        appliedJob.setCompany(acme);
        appliedJob.setActive(true);
        appliedJob = jobRepository.save(appliedJob);

        Application app = new Application();
        app.setStudentId(studentRecord.getId());
        app.setJobId(appliedJob.getId());
        app = applicationRepository.save(app);

        mockMvc.perform(delete("/api/jobs/" + appliedJob.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        assertThat(jobRepository.existsById(appliedJob.getId())).isTrue();
        assertThat(applicationRepository.existsById(app.getId())).isTrue();

        // Job with NO applications -> DELETE succeeds
        Job unusedJob = new Job();
        unusedJob.setTitle("Expired Role");
        unusedJob.setLocation("Remote");
        unusedJob.setJobType("Internship");
        unusedJob.setSalary(200000.0);
        unusedJob.setApplicationDeadline(LocalDate.now().minusDays(1));
        unusedJob.setCompany(globex);
        unusedJob.setActive(true);
        unusedJob = jobRepository.save(unusedJob);

        // Student cannot apply past deadline -> 400
        mockMvc.perform(post("/api/applications/" + unusedJob.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/jobs/" + unusedJob.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        assertThat(jobRepository.existsById(unusedJob.getId())).isFalse();
    }

    @Test
    void validationAndAuthorizationChecks() throws Exception {
        Job job = new Job();
        job.setTitle("Test Job");
        job.setLocation("Chennai");
        job.setJobType("Full-time");
        job.setSalary(700000.0);
        job.setCompany(acme);
        job.setActive(true);
        job = jobRepository.save(job);

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isUnauthorized());

        // Student can view jobs -> 200
        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Student cannot create/update/delete -> 403
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Blocked",
                                  "location": "Delhi",
                                  "jobType": "Full-time",
                                  "salary": 500000,
                                  "companyId": %d
                                }
                                """.formatted(acme.getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/jobs/" + job.getId())
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Blocked",
                                  "location": "Delhi",
                                  "jobType": "Full-time",
                                  "salary": 500000,
                                  "companyId": %d
                                }
                                """.formatted(acme.getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/jobs/" + job.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Negative salary -> 400
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bad Salary",
                                  "location": "Delhi",
                                  "jobType": "Full-time",
                                  "salary": -100,
                                  "companyId": %d
                                }
                                """.formatted(acme.getId())))
                .andExpect(status().isBadRequest());

        // Missing company -> 404
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "No Company",
                                  "location": "Delhi",
                                  "jobType": "Full-time",
                                  "salary": 500000,
                                  "companyId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Missing job -> 404
        mockMvc.perform(get("/api/jobs/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}
