package com.aiswarya.placementportal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.aiswarya.placementportal.entity.User;
import com.aiswarya.placementportal.repository.ApplicationRepository;
import com.aiswarya.placementportal.repository.ApplicationStatusHistoryRepository;
import com.aiswarya.placementportal.repository.CompanyRepository;
import com.aiswarya.placementportal.repository.JobRepository;
import com.aiswarya.placementportal.repository.StudentRepository;
import com.aiswarya.placementportal.repository.UserRepository;
import com.aiswarya.placementportal.service.JwtService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.Filter;

@SpringBootTest
class AuthSecurityTests {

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

    @Value("${jwt.secret}")
    private String jwtSecret;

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
    void registerLoginPasswordChangeAndDuplicatePrevention() throws Exception {
        // Register with mixed-case email -> normalized to lowercase, always STUDENT role
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Priya Nair",
                                  "email": "Priya.Nair@Example.com",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isOk());

        User saved = userRepository.findByEmail("priya.nair@example.com").orElseThrow();
        assertThat(saved.getRole()).isEqualTo("STUDENT");
        assertThat(saved.getPassword()).isNotEqualTo("Password123");
        assertThat(passwordEncoder.matches("Password123", saved.getPassword())).isTrue();
        assertThat(studentRepository.existsByEmail("priya.nair@example.com")).isTrue();

        // Duplicate registration (different case) -> 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Priya Duplicate",
                                  "email": "PRIYA.NAIR@example.com",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isConflict());

        // Invalid password -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "priya.nair@example.com",
                                  "password": "WrongPassword"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        // Valid login (mixed-case email) -> plain-string JWT returned
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "PRIYA.NAIR@Example.com",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String studentToken = loginResult.getResponse().getContentAsString().replaceAll("^\"|\"$", "").trim();
        assertThat(studentToken.split("\\.")).hasSize(3);

        // Unauthenticated password change -> 401
        mockMvc.perform(put("/api/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "Password123",
                                  "newPassword": "NewPassword456"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        // Wrong current password -> 400
        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "WrongCurrent",
                                  "newPassword": "NewPassword456"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Valid password change -> 200
        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "Password123",
                                  "newPassword": "NewPassword456"
                                }
                                """))
                .andExpect(status().isOk());

        // Old password fails, new password succeeds
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "priya.nair@example.com",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "priya.nair@example.com",
                                  "password": "NewPassword456"
                                }
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void tokenValidationAndRoleProtection() throws Exception {
        User student = new User();
        student.setName("Rahul");
        student.setEmail("rahul@example.com");
        student.setPassword(passwordEncoder.encode("Password123"));
        student.setRole("STUDENT");
        student = userRepository.save(student);
        String studentToken = jwtService.generateToken(student);

        // Missing token -> 401
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));

        // Malformed header -> 401
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Basic abc123"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid Authorization header"));

        // Tampered / invalid JWT -> 401
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired JWT token"));

        // Expired JWT -> 401
        String expiredToken = Jwts.builder()
                .subject("rahul@example.com")
                .claim("role", "STUDENT")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000L))
                .expiration(new Date(System.currentTimeMillis() - 60_000L))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/students/profile")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired JWT token"));

        // Student accessing admin endpoint -> 403
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        // Admin accessing admin endpoint -> 200
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Deleted user with valid token -> 401
        userRepository.delete(student);
        mockMvc.perform(get("/api/students/profile")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid JWT claims"));
    }
}
