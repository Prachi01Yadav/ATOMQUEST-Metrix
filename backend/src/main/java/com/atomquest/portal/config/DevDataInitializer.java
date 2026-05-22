package com.atomquest.portal.config;

import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("dev")
@RequiredArgsConstructor
@Slf4j
public class DevDataInitializer {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    CommandLineRunner seedDemoUsers() {
        return args -> {
            if (userRepository.existsByEmail("admin@demo.com")) {
                return;
            }

            User admin = User.builder()
                    .email("admin@demo.com")
                    .hashedPassword(passwordEncoder.encode("Admin@123"))
                    .fullName("Demo Admin")
                    .role(Role.ADMIN)
                    .department("HR")
                    .build();

            User manager1 = User.builder()
                    .email("manager1@demo.com")
                    .hashedPassword(passwordEncoder.encode("Mgr@123"))
                    .fullName("Manager One")
                    .role(Role.MANAGER)
                    .department("Operations")
                    .build();

            User manager2 = User.builder()
                    .email("manager2@demo.com")
                    .hashedPassword(passwordEncoder.encode("Mgr@123"))
                    .fullName("Manager Two")
                    .role(Role.MANAGER)
                    .department("Sales")
                    .build();

            userRepository.save(admin);
            userRepository.save(manager1);
            userRepository.save(manager2);

            for (int i = 1; i <= 4; i++) {
                User manager = i <= 2 ? manager1 : manager2;
                userRepository.save(User.builder()
                        .email("emp" + i + "@demo.com")
                        .hashedPassword(passwordEncoder.encode("Emp@123"))
                        .fullName("Employee " + i)
                        .role(Role.EMPLOYEE)
                        .manager(manager)
                        .department(manager.getDepartment())
                        .build());
            }

            log.info("Seeded demo users (admin@demo.com / Admin@123, etc.)");
        };
    }
}
