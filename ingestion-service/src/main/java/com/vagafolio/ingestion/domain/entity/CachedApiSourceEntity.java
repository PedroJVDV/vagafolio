package com.vagafolio.ingestion.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;
import com.vagafolio.events.enums.ExternalApiAuthMode;
import com.vagafolio.events.enums.ExternalApiRequestMethod;

/**
 * Espelho local das APIs externas sincronizadas via ExternalApiConfigSyncEvent.
 * Inicia vazia no banco de dados.
 */
@Entity
@Table(name = "cached_api_sources", schema = "ingestion")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedApiSourceEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "base_url", nullable = false, length = 1024)
    private String baseUrl;

    @Column(name = "encrypted_api_key", columnDefinition = "TEXT")
    private String encryptedApiKey;

    @Column(name = "auth_header_name")
    private String authHeaderName;

    @Column(name = "additional_header_name", length = 100)
    private String additionalHeaderName;

    @Column(name = "encrypted_additional_header_value", columnDefinition = "TEXT")
    private String encryptedAdditionalHeaderValue;

    @Column(name = "auth_mode", length = 16)
    private ExternalApiAuthMode authMode;

    @Column(name = "auth_parameter_name", length = 100)
    private String authParameterName;

    @Column(name = "request_method", length = 8)
    private ExternalApiRequestMethod requestMethod;

    @Column(name = "request_body", columnDefinition = "TEXT")
    private String requestBody;

    @Column(name = "enabled_for_all_users", nullable = false)
    private boolean enabledForAllUsers;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
