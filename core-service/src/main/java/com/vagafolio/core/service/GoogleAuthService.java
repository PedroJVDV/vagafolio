package com.vagafolio.core.service;

import com.vagafolio.core.config.JwtService;
import com.vagafolio.core.domain.entity.UserEntity;
import com.vagafolio.core.domain.enums.UserRole;
import com.vagafolio.core.dto.auth.AuthResponse;
import com.vagafolio.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GoogleAuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtDecoder googleIdTokenDecoder;

    @Value("${app.google.client-id:}")
    private String clientId;

    public boolean isEnabled() {
        return clientId != null && !clientId.isBlank();
    }

    public String getClientId() {
        return isEnabled() ? clientId : null;
    }

    @Transactional
    public AuthResponse signIn(String credential) {
        if (!isEnabled()) {
            throw new IllegalStateException("Login Google não está configurado.");
        }

        Jwt claims = verifyCredential(credential);
        String subject = claims.getSubject();
        String email = claims.getClaimAsString("email").trim().toLowerCase();
        String fallbackName = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        if (fallbackName.length() > 150) {
            fallbackName = fallbackName.substring(0, 150);
        }
        String displayName = claims.getClaimAsString("name");
        if (displayName == null || displayName.isBlank()) {
            displayName = fallbackName;
        }
        if (displayName.length() > 150) {
            displayName = displayName.substring(0, 150);
        }
        String resolvedName = displayName;

        UserEntity user = userRepository.findByGoogleSubject(subject).orElseGet(() -> {
            UserEntity existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
            if (existing != null) {
                if (existing.getRole() == UserRole.ADMIN) {
                    throw new BadCredentialsException("Credenciais Google não autorizadas.");
                }
                if (existing.getGoogleSubject() != null && !existing.getGoogleSubject().equals(subject)) {
                    throw new BadCredentialsException("Credenciais Google não autorizadas.");
                }
                existing.setGoogleSubject(subject);
                return userRepository.save(existing);
            }

            UserEntity created = UserEntity.builder()
                    .name(resolvedName)
                    .email(email)
                    .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .googleSubject(subject)
                    .role(UserRole.USER)
                    .build();
            return userRepository.save(created);
        });

        return AuthResponse.builder()
                .token(jwtService.generateToken(user))
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }

    private Jwt verifyCredential(String credential) {
        if (credential == null || credential.isBlank() || credential.length() > 8192) {
            throw new BadCredentialsException("Credenciais Google inválidas.");
        }

        try {
            Jwt claims = googleIdTokenDecoder.decode(credential);
            if (claims.getAudience() == null || !claims.getAudience().contains(clientId)
                    || !isGoogleIssuer(String.valueOf(claims.getIssuer()))
                    || !Boolean.TRUE.equals(claims.getClaimAsBoolean("email_verified"))
                    || claims.getSubject() == null
                    || claims.getSubject().isBlank()
                    || claims.getClaimAsString("email") == null
                    || !claims.getClaimAsString("email").contains("@")
                    || claims.getClaimAsString("email").length() > 255) {
                throw new BadCredentialsException("Credenciais Google inválidas.");
            }
            return claims;
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BadCredentialsException("Credenciais Google inválidas.", ex);
        }
    }

    private boolean isGoogleIssuer(String issuer) {
        return "https://accounts.google.com".equals(issuer) || "accounts.google.com".equals(issuer);
    }
}
