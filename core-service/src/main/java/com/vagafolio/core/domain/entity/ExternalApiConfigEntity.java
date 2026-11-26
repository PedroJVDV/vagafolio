package com.vagafolio.core.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import com.vagafolio.events.enums.ExternalApiAuthMode;
import com.vagafolio.events.enums.ExternalApiRequestMethod;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "external_api_configs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExternalApiConfigEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "base_url", nullable = false, length = 512)
    private String baseUrl;

    @Column(name = "encrypted_api_key", columnDefinition = "TEXT")
    private String encryptedApiKey;

    @Column(name = "auth_header_name", length = 100)
    private String authHeaderName;

    @Column(name = "additional_header_name", length = 100)
    private String additionalHeaderName;

    @Column(name = "encrypted_additional_header_value", columnDefinition = "TEXT")
    private String encryptedAdditionalHeaderValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_mode", length = 16)
    private ExternalApiAuthMode authMode;

    @Column(name = "auth_parameter_name", length = 100)
    private String authParameterName;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_method", length = 8)
    private ExternalApiRequestMethod requestMethod;

    @Column(name = "request_body", columnDefinition = "TEXT")
    private String requestBody;

    @Column(name = "enabled_for_all_users", nullable = false)
    private boolean enabledForAllUsers;

    @Column(name = "updated_by_admin_id")
    private UUID updatedByAdminId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touchTimestamp() {
        this.updatedAt = Instant.now();
    }
}
