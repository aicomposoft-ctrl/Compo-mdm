package com.compo.mdm.config;

import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRole;
import com.compo.mdm.entity.UserRoleAssignment;
import com.compo.mdm.repository.RoleRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        log.info("DataInitializer: Starting user initialization...");
        try {
            User admin;
            // Создаём пользователя admin, если его ещё нет
            if (!userRepository.existsByUsername("admin")) {
                log.info("DataInitializer: Admin user not found, creating...");
                String encodedPassword = passwordEncoder.encode("admin");
                log.debug("DataInitializer: Encoded password: {}", encodedPassword);

                admin = User.builder()
                        .username("admin")
                        .password(encodedPassword)
                        .email("admin@mdm.local")
                        .role(UserRole.ADMIN)
                        .enabled(true)
                        .build();
                admin = userRepository.save(admin);
                log.info("DataInitializer: Default admin user created successfully! ID: {}, Username: admin, Password: admin", admin.getId());
            } else {
                log.info("DataInitializer: Admin user already exists");
                admin = userRepository.findByUsername("admin").orElse(null);
                if (admin != null) {
                    log.info("DataInitializer: Admin user details - ID: {}, Enabled: {}, Role: {}",
                            admin.getId(), admin.getEnabled(), admin.getRole());
                    // Проверяем пароль
                    boolean passwordMatches = passwordEncoder.matches("admin", admin.getPassword());
                    log.info("DataInitializer: Password 'admin' matches: {}", passwordMatches);
                    if (!passwordMatches) {
                        log.warn("DataInitializer: Admin password doesn't match! Updating password...");
                        admin.setPassword(passwordEncoder.encode("admin"));
                        userRepository.save(admin);
                        log.info("DataInitializer: Admin password updated");
                    }
                }
            }

            // Назначаем роль ADMIN из системы прав (user_roles) — требуется для hasPermission
            final User adminUser = admin;
            if (adminUser != null) {
                roleRepository.findByName("ADMIN").ifPresent(adminRole -> {
                    if (!userRoleRepository.existsByUserIdAndRoleId(adminUser.getId(), adminRole.getId())) {
                        try {
                            var ur = UserRoleAssignment.builder()
                                    .user(adminUser)
                                    .role(adminRole)
                                    .assignedAt(LocalDateTime.now())
                                    .build();
                            userRoleRepository.save(ur);
                            log.info("DataInitializer: Assigned ADMIN role to admin user for permission system");
                        } catch (Exception e) {
                            log.warn("DataInitializer: Could not assign ADMIN role: {}", e.getMessage());
                        }
                    }
                });
            }
        } catch (Exception e) {
            log.error("DataInitializer: Error initializing admin user", e);
        }
    }
}
