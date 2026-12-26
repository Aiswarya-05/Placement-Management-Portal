
package com.aiswarya.placementportal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.aiswarya.placementportal.entity.User;
import com.aiswarya.placementportal.repository.UserRepository;

@SpringBootApplication
public class PlacementportalApplication {

	public static void main(String[] args) {
		SpringApplication.run(PlacementportalApplication.class, args);
	}

	@Bean
	CommandLineRunner createAdmin(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${admin.password}") String adminPassword) {

		return args -> {

			if (!userRepository.existsByEmail("admin@gmail.com")) {

				User admin = new User();

				admin.setName("Admin");
				admin.setEmail("admin@gmail.com");
				admin.setPassword(passwordEncoder.encode(adminPassword));
				admin.setRole("ADMIN");

				userRepository.save(admin);
			}
		};
	}
}
