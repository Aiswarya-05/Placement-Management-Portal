
package com.aiswarya.placementportal.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtAuthenticationFilter;
        private final String allowedOrigins;

        public SecurityConfig(
                        JwtAuthenticationFilter jwtAuthenticationFilter,
                        @Value("${cors.allowed-origins:http://localhost:5173}") String allowedOrigins) {
                this.jwtAuthenticationFilter = jwtAuthenticationFilter;
                this.allowedOrigins = allowedOrigins;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http) throws Exception {

                http
                                // CORS Configuration
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                                // Disable CSRF for REST APIs
                                .csrf(csrf -> csrf.disable())

                                // JWT-based stateless authentication
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                                // Unauthorized response
                                .exceptionHandling(ex -> ex
                                                .authenticationEntryPoint(
                                                                (request, response, authException) -> writeJson(
                                                                                response,
                                                                                HttpServletResponse.SC_UNAUTHORIZED,
                                                                                "Unauthorized"))
                                                .accessDeniedHandler(
                                                                (request, response, accessDeniedException) -> writeJson(
                                                                                response,
                                                                                HttpServletResponse.SC_FORBIDDEN,
                                                                                "Access denied")))

                                // Authorization rules
                                .authorizeHttpRequests(auth -> auth

                                                // Public authentication endpoints (login and register only)
                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/auth/login",
                                                                "/api/auth/register")
                                                .permitAll()

                                                .requestMatchers("/error")
                                                .permitAll()

                                                // Authenticated account endpoints
                                                .requestMatchers(
                                                                HttpMethod.PUT,
                                                                "/api/auth/change-password")
                                                .authenticated()

                                                // Admin application endpoints
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/applications/all")
                                                .hasRole("ADMIN")

                                                .requestMatchers(
                                                                HttpMethod.PUT,
                                                                "/api/applications/*/status")
                                                .hasRole("ADMIN")

                                                // Student application endpoints
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/applications/my-applications")
                                                .hasRole("STUDENT")

                                                // Single application details (ownership enforced in service)
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/applications/*")
                                                .hasAnyRole("ADMIN", "STUDENT")

                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/applications/*")
                                                .hasRole("STUDENT")

                                                // Student dashboard - GET only
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/students/dashboard")
                                                .hasRole("STUDENT")

                                                // Student own profile - GET only
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/students/profile")
                                                .hasRole("STUDENT")

                                                // Student own profile - PUT only
                                                .requestMatchers(
                                                                HttpMethod.PUT,
                                                                "/api/students/profile")
                                                .hasRole("STUDENT")

                                                // All other student management endpoints - ADMIN only
                                                .requestMatchers(
                                                                "/api/students",
                                                                "/api/students/**")
                                                .hasRole("ADMIN")

                                                // View placements, companies and jobs
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/placements/**",
                                                                "/api/companies/**",
                                                                "/api/jobs/**")
                                                .hasAnyRole("ADMIN", "STUDENT")

                                                // Manage placements, companies and jobs - ADMIN only
                                                .requestMatchers(
                                                                "/api/placements/**",
                                                                "/api/companies/**",
                                                                "/api/jobs/**")
                                                .hasRole("ADMIN")

                                                // Admin dashboard and other admin endpoints
                                                .requestMatchers("/api/admin/**")
                                                .hasRole("ADMIN")

                                                // All remaining endpoints require authentication
                                                .anyRequest().authenticated())

                                // JWT Authentication Filter
                                .addFilterBefore(
                                                jwtAuthenticationFilter,
                                                UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }

        // CORS Configuration
        @Bean
        public CorsConfigurationSource corsConfigurationSource() {

                CorsConfiguration configuration = new CorsConfiguration();

                List<String> origins = Arrays.stream(allowedOrigins.split(","))
                                .map(String::trim)
                                .filter(origin -> !origin.isEmpty())
                                .toList();
                configuration.setAllowedOrigins(origins);

                configuration.setAllowedMethods(
                                List.of(
                                                "GET",
                                                "POST",
                                                "PUT",
                                                "DELETE",
                                                "OPTIONS"));

                configuration.setAllowedHeaders(
                                List.of(
                                                "Authorization",
                                                "Content-Type"));

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

                source.registerCorsConfiguration(
                                "/**",
                                configuration);

                return source;
        }

        // Password Encoder
        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        private void writeJson(HttpServletResponse response, int status, String message) throws java.io.IOException {
                response.setStatus(status);
                response.setContentType("application/json");
                String escaped = message == null ? "" : message.replace("\\", "\\\\").replace("\"", "\\\"");
                response.getWriter().write("{\"message\":\"" + escaped + "\"}");
        }
}
