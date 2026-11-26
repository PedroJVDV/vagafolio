package com.vagafolio.core.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.vagafolio.events.enums.ExternalApiAuthMode;
import com.vagafolio.events.enums.ExternalApiRequestMethod;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExternalApiConfigRequest {

    @NotBlank(message = "Nome da API é obrigatório")
    @Size(max = 150, message = "Nome deve ter no máximo 150 caracteres")
    private String name;

    @NotBlank(message = "URL base é obrigatória")
    @Size(max = 512, message = "URL base deve ter no máximo 512 caracteres")
    @SafeExternalUrl
    private String baseUrl;

    @Size(max = 1024, message = "API Key muito longa")
    private String apiKey;

    @Size(max = 100, message = "Nome do header deve ter no máximo 100 caracteres")
    private String authHeaderName;

    @Size(max = 100, message = "Nome do header adicional deve ter no máximo 100 caracteres")
    private String additionalHeaderName;

    @Size(max = 4096, message = "Valor do header adicional muito longo")
    private String additionalHeaderValue;

    private ExternalApiAuthMode authMode;

    @Size(max = 100, message = "Nome do parâmetro de autenticação deve ter no máximo 100 caracteres")
    private String authParameterName;

    private ExternalApiRequestMethod requestMethod;

    @Size(max = 10000, message = "Body JSON deve ter no máximo 10000 caracteres")
    private String requestBody;

    private boolean enabledForAllUsers;
}
