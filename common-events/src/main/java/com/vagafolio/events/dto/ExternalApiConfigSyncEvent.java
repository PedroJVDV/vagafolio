package com.vagafolio.events.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;
import com.vagafolio.events.enums.ExternalApiAuthMode;
import com.vagafolio.events.enums.ExternalApiRequestMethod;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExternalApiConfigSyncEvent {
    private UUID id;
    private String name;
    private String baseUrl;
    private String encryptedApiKey;
    private String authHeaderName;
    private String additionalHeaderName;
    private String encryptedAdditionalHeaderValue;
    private ExternalApiAuthMode authMode;
    private String authParameterName;
    private ExternalApiRequestMethod requestMethod;
    private String requestBody;
    private boolean enabledForAllUsers;
    private boolean deleted;
}
