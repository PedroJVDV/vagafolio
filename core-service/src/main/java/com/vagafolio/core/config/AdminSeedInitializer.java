package com.vagafolio.core.config;

import com.vagafolio.core.domain.entity.UserEntity;
import com.vagafolio.core.domain.enums.UserRole;
import com.vagafolio.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeedInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin-seed.email:}")
    private String adminEmail;

    @Value("${app.admin-seed.password:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("Admin seed ignorado: ADMIN_SEED_EMAIL ou ADMIN_SEED_PASSWORD não configurados.");
            return;
        }

        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.info("Admin seed já existe para o e-mail configurado.");
            return;
        }

        UserEntity admin = UserEntity.builder()
                .name("Administrador VagaFolio")
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(adminPassword))
                .role(UserRole.ADMIN)
                .build();

        userRepository.save(admin);
        log.info("Usuário ADMIN inicial criado com sucesso.");
    }
}
