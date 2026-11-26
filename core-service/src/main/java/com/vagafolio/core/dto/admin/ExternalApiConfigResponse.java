package com.vagafolio.core.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;
import com.vagafolio.events.enums.ExternalApiAuthMode;
import com.vagafolio.events.enums.ExternalApiRequestMethod;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExternalApiConfigResponse {
    private UUID id;
    private String name;
    private String baseUrl;
    private String authHeaderName;
    private String additionalHeaderName;
    private boolean additionalHeaderValueConfigured;
    private ExternalApiAuthMode authMode;
    private String authParameterName;
    private ExternalApiRequestMethod requestMethod;
    private String requestBody;
    private boolean enabledForAllUsers;
    private boolean apiKeyConfigured;
    private String maskedKey;
    private Instant updatedAt;
}
