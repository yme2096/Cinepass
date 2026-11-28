package com.cinepass.user.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.cinepass.user.entity.User;
import com.cinepass.user.repository.UserRepository;

@Configuration
public class AdminAccountInitializer {
    @Bean
    ApplicationRunner createConfiguredAdmin(
            UserRepository users,
            PasswordEncoder encoder,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword) {
        return args -> {
            if (adminEmail == null || adminEmail.isBlank() ||
                    adminPassword == null || adminPassword.length() < 8) {
                System.out.println("CinePass admin bootstrap skipped. Configure CINEPASS_ADMIN_EMAIL and CINEPASS_ADMIN_PASSWORD.");
                return;
            }
            User admin = users.findByEmail(adminEmail).orElseGet(User::new);
            boolean isNew = admin.getId() == null;
            if (isNew) {
                admin.setName("CinePass Administrator");
                admin.setEmail(adminEmail);
                admin.setPassword(encoder.encode(adminPassword));
            }
            admin.setRole("ADMIN");
            users.save(admin);
            System.out.println("CinePass administrator account is ready: " + adminEmail);
        };
    }
}
