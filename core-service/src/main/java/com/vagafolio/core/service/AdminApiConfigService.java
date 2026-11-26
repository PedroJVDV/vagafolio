package com.vagafolio.core.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.core.config.EncryptionService;
import com.vagafolio.core.domain.entity.ExternalApiConfigEntity;
import com.vagafolio.core.dto.admin.ApiConnectionTestResponse;
import com.vagafolio.core.dto.admin.ExternalApiConfigRequest;
import com.vagafolio.core.dto.admin.ExternalApiConfigResponse;
import com.vagafolio.core.dto.admin.SafeExternalUrlValidator;
import com.vagafolio.core.exception.ResourceNotFoundException;
import com.vagafolio.core.repository.ExternalApiConfigRepository;
import com.vagafolio.events.RabbitMQConstants;
import com.vagafolio.events.dto.ExternalApiConfigSyncEvent;
import com.vagafolio.events.enums.ExternalApiAuthMode;
import com.vagafolio.events.enums.ExternalApiRequestMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.http.HttpClient;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminApiConfigService {

    private static final List<String> JOB_ARRAY_FIELDS = List.of(
            "data", "jobs", "results", "items", "content", "vacancies"
    );

    private final ExternalApiConfigRepository repository;
    private final EncryptionService encryptionService;
    private final RabbitTemplate rabbitTemplate;
    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<ExternalApiConfigResponse> listAll() {
        return repository.findAllByOrderByUpdatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ExternalApiConfigResponse create(UUID adminId, ExternalApiConfigRequest request) {
        String authHeaderName = normalizeHeaderName(request.getAuthHeaderName(), "header de autenticação");
        String additionalHeaderName = normalizeHeaderName(request.getAdditionalHeaderName(), "header adicional");
        String additionalHeaderValue = trimToNull(request.getAdditionalHeaderValue());
        ExternalApiAuthMode authMode = normalizeAuthMode(request.getAuthMode(), authHeaderName);
        ExternalApiRequestMethod requestMethod = normalizeRequestMethod(request.getRequestMethod());
        String authParameterName = trimToNull(request.getAuthParameterName());
        String apiKey = trimToNull(request.getApiKey());
        validateRequestSettings(authMode, requestMethod, apiKey, authHeaderName, authParameterName,
                request.getRequestBody(), additionalHeaderName, additionalHeaderValue);

        String encryptedKey = null;
        if (apiKey != null) {
            encryptedKey = encryptionService.encrypt(apiKey);
        }

        ExternalApiConfigEntity entity = ExternalApiConfigEntity.builder()
                .name(request.getName().trim())
                .baseUrl(request.getBaseUrl().trim())
                .encryptedApiKey(encryptedKey)
                .authHeaderName(authHeaderName)
                .additionalHeaderName(additionalHeaderName)
                .encryptedAdditionalHeaderValue(additionalHeaderValue != null
                        ? encryptionService.encrypt(additionalHeaderValue)
                        : null)
                .authMode(authMode)
                .authParameterName(authParameterName)
                .requestMethod(requestMethod)
                .requestBody(normalizeRequestBody(requestMethod, request.getRequestBody()))
                .enabledForAllUsers(request.isEnabledForAllUsers())
                .updatedByAdminId(adminId)
                .build();

        ExternalApiConfigEntity saved = repository.save(entity);
        publishSyncEvent(saved, false);
        return toResponse(saved);
    }

    @Transactional
    public ExternalApiConfigResponse update(UUID adminId, UUID id, ExternalApiConfigRequest request) {
        ExternalApiConfigEntity entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Configuração de API externa não encontrada"));

        String apiKey = trimToNull(request.getApiKey());
        if (apiKey == null) {
            apiKey = encryptionService.decrypt(entity.getEncryptedApiKey());
        }
        String authHeaderName = normalizeHeaderName(request.getAuthHeaderName(), "header de autenticação");
        String additionalHeaderName = normalizeHeaderName(request.getAdditionalHeaderName(), "header adicional");
        String additionalHeaderValue = trimToNull(request.getAdditionalHeaderValue());
        String existingAdditionalHeaderName = trimToNull(entity.getAdditionalHeaderName());
        boolean keepExistingAdditionalValue = additionalHeaderValue == null
                && additionalHeaderName != null
                && additionalHeaderName.equalsIgnoreCase(existingAdditionalHeaderName)
                && entity.getEncryptedAdditionalHeaderValue() != null;
        if (keepExistingAdditionalValue) {
            additionalHeaderValue = encryptionService.decrypt(entity.getEncryptedAdditionalHeaderValue());
        }
        ExternalApiAuthMode authMode = normalizeAuthMode(request.getAuthMode(), authHeaderName);
        ExternalApiRequestMethod requestMethod = normalizeRequestMethod(request.getRequestMethod());
        String authParameterName = trimToNull(request.getAuthParameterName());
        validateRequestSettings(authMode, requestMethod, apiKey, authHeaderName, authParameterName,
                request.getRequestBody(), additionalHeaderName, additionalHeaderValue);

        entity.setName(request.getName().trim());
        entity.setBaseUrl(request.getBaseUrl().trim());
        entity.setAuthHeaderName(authHeaderName);
        entity.setAdditionalHeaderName(additionalHeaderName);
        if (additionalHeaderName == null) {
            entity.setEncryptedAdditionalHeaderValue(null);
        } else if (!keepExistingAdditionalValue) {
            entity.setEncryptedAdditionalHeaderValue(encryptionService.encrypt(additionalHeaderValue));
        }
        entity.setAuthMode(authMode);
        entity.setAuthParameterName(authParameterName);
        entity.setRequestMethod(requestMethod);
        entity.setRequestBody(normalizeRequestBody(requestMethod, request.getRequestBody()));
        entity.setEnabledForAllUsers(request.isEnabledForAllUsers());
        entity.setUpdatedByAdminId(adminId);

        if (trimToNull(request.getApiKey()) != null) {
            entity.setEncryptedApiKey(encryptionService.encrypt(apiKey));
        }

        ExternalApiConfigEntity saved = repository.save(entity);
        publishSyncEvent(saved, false);
        return toResponse(saved);
    }

    @Transactional
    public ExternalApiConfigResponse togglePublic(UUID adminId, UUID id) {
        ExternalApiConfigEntity entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Configuração de API externa não encontrada"));

        entity.setEnabledForAllUsers(!entity.isEnabledForAllUsers());
        entity.setUpdatedByAdminId(adminId);

        ExternalApiConfigEntity saved = repository.save(entity);
        publishSyncEvent(saved, false);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ApiConnectionTestResponse testConnection(UUID id) {
        ExternalApiConfigEntity entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Configuração de API externa não encontrada"));

        if (!new SafeExternalUrlValidator().isValid(entity.getBaseUrl(), null)) {
            return testResult(false, null, "URL inválida ou bloqueada por segurança.");
        }

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        RestClient restClient = restClientBuilder.clone()
                .requestFactory(requestFactory)
                .build();

        String apiKey = encryptionService.decrypt(entity.getEncryptedApiKey());
        String additionalHeaderValue = encryptionService.decrypt(entity.getEncryptedAdditionalHeaderValue());

        try {
            var response = executeRequest(restClient, entity, apiKey, additionalHeaderValue)
                    .retrieve().toEntity(JsonNode.class);
            int statusCode = response.getStatusCode().value();
            Integer jobsFound = countJobs(response.getBody());
            String message = statusCode >= 300
                    ? "A API respondeu com HTTP " + statusCode + "."
                    : jobsFound == null
                        ? "API respondeu com sucesso (HTTP " + statusCode
                            + "), mas o formato da resposta não contém uma lista de vagas reconhecida."
                        : jobsFound == 0
                            ? "API respondeu com sucesso (HTTP " + statusCode
                                + "), mas não encontrou vagas com os filtros atuais."
                            : "API respondeu com sucesso (HTTP " + statusCode + ") e encontrou "
                                + jobsFound + " vaga(s). O teste não importa vagas; a ingestão ocorre a cada 30 minutos.";
            ApiConnectionTestResponse result = testResult(statusCode < 300, statusCode, message);
            result.setJobsFound(jobsFound);
            return result;
        } catch (RestClientResponseException ex) {
            int statusCode = ex.getStatusCode().value();
            String message = "A API está acessível, mas respondeu com HTTP " + statusCode
                    + ". Verifique o método, a URL e as credenciais configuradas.";
            return testResult(true, statusCode, message);
        } catch (ResourceAccessException ex) {
            return testResult(false, null, "Não foi possível conectar à API dentro do tempo limite.");
        } catch (IllegalArgumentException ex) {
            return testResult(false, null, "Configuração inválida para testar a API: " + ex.getMessage());
        }
    }

    @Transactional
    public void delete(UUID id) {
        ExternalApiConfigEntity entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Configuração de API externa não encontrada"));

        repository.delete(entity);
        publishSyncEvent(entity, true);
    }

    private void publishSyncEvent(ExternalApiConfigEntity entity, boolean deleted) {
        ExternalApiConfigSyncEvent event = ExternalApiConfigSyncEvent.builder()
                .id(entity.getId())
                .name(entity.getName())
                .baseUrl(entity.getBaseUrl())
                .encryptedApiKey(deleted ? null : entity.getEncryptedApiKey())
                .authHeaderName(entity.getAuthHeaderName())
                .additionalHeaderName(entity.getAdditionalHeaderName())
                .encryptedAdditionalHeaderValue(deleted ? null : entity.getEncryptedAdditionalHeaderValue())
                .authMode(normalizeAuthMode(entity.getAuthMode(), entity.getAuthHeaderName()))
                .authParameterName(entity.getAuthParameterName())
                .requestMethod(normalizeRequestMethod(entity.getRequestMethod()))
                .requestBody(entity.getRequestBody())
                .enabledForAllUsers(entity.isEnabledForAllUsers())
                .deleted(deleted)
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConstants.EXCHANGE_EVENTS,
                RabbitMQConstants.ROUTING_KEY_API_CONFIG_SYNC,
                event
        );
    }

    private ExternalApiConfigResponse toResponse(ExternalApiConfigEntity entity) {
        boolean configured = entity.getEncryptedApiKey() != null && !entity.getEncryptedApiKey().isBlank();
        String maskedKey = configured ? buildMaskedKey(entity.getEncryptedApiKey()) : null;

        return ExternalApiConfigResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .baseUrl(entity.getBaseUrl())
                .authHeaderName(entity.getAuthHeaderName())
                .additionalHeaderName(entity.getAdditionalHeaderName())
                .additionalHeaderValueConfigured(entity.getEncryptedAdditionalHeaderValue() != null
                        && !entity.getEncryptedAdditionalHeaderValue().isBlank())
                .authMode(normalizeAuthMode(entity.getAuthMode(), entity.getAuthHeaderName()))
                .authParameterName(entity.getAuthParameterName())
                .requestMethod(normalizeRequestMethod(entity.getRequestMethod()))
                .requestBody(entity.getRequestBody())
                .enabledForAllUsers(entity.isEnabledForAllUsers())
                .apiKeyConfigured(configured)
                .maskedKey(maskedKey)
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private String buildMaskedKey(String encryptedApiKey) {
        try {
            String plain = encryptionService.decrypt(encryptedApiKey);
            if (plain == null || plain.length() <= 4) {
                return "****";
            }
            return "****" + plain.substring(plain.length() - 4);
        } catch (Exception ex) {
            return "****";
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeHeaderName(String value, String label) {
        String headerName = trimToNull(value);
        if (headerName != null && !headerName.matches("[!#$%&'*+.^_`|~0-9A-Za-z-]+")) {
            throw new IllegalArgumentException("Nome inválido para o " + label);
        }
        return headerName;
    }

    private ExternalApiAuthMode normalizeAuthMode(ExternalApiAuthMode mode, String authHeaderName) {
        if (mode != null) {
            return mode;
        }
        return trimToNull(authHeaderName) != null ? ExternalApiAuthMode.HEADER : ExternalApiAuthMode.NONE;
    }

    private ExternalApiRequestMethod normalizeRequestMethod(ExternalApiRequestMethod method) {
        return method != null ? method : ExternalApiRequestMethod.GET;
    }

    private void validateRequestSettings(
            ExternalApiAuthMode authMode,
            ExternalApiRequestMethod requestMethod,
            String apiKey,
            String authHeaderName,
            String authParameterName,
            String requestBody,
            String additionalHeaderName,
            String additionalHeaderValue) {
        if (authMode != ExternalApiAuthMode.NONE && (apiKey == null || apiKey.isBlank())) {
            throw new IllegalArgumentException("Informe a API Key para o modo de autenticação selecionado");
        }
        if (authMode == ExternalApiAuthMode.HEADER && authHeaderName == null) {
            throw new IllegalArgumentException("Informe o nome do header para autenticação por header");
        }
        if (authMode == ExternalApiAuthMode.QUERY && authParameterName == null) {
            throw new IllegalArgumentException("Informe o nome do parâmetro para autenticação por query string");
        }
        if (apiKey != null && (apiKey.contains("\r") || apiKey.contains("\n"))) {
            throw new IllegalArgumentException("A API Key não pode conter quebras de linha");
        }
        if (additionalHeaderName == null && additionalHeaderValue != null) {
            throw new IllegalArgumentException("Informe o nome do header adicional");
        }
        if (additionalHeaderName != null && additionalHeaderValue == null) {
            throw new IllegalArgumentException("Informe o valor do header adicional");
        }
        if (additionalHeaderValue != null
                && (additionalHeaderValue.contains("\r") || additionalHeaderValue.contains("\n"))) {
            throw new IllegalArgumentException("O valor do header adicional não pode conter quebras de linha");
        }
        normalizeRequestBody(requestMethod, requestBody);
    }

    private String normalizeRequestBody(ExternalApiRequestMethod requestMethod, String requestBody) {
        String body = trimToNull(requestBody);
        if (body == null) {
            return null;
        }
        if (requestMethod != ExternalApiRequestMethod.POST) {
            throw new IllegalArgumentException("Body JSON só pode ser configurado para requisições POST");
        }
        try {
            JsonNode parsed = objectMapper.readTree(body);
            if (parsed == null || !parsed.isObject()) {
                throw new IllegalArgumentException("O body da requisição deve ser um objeto JSON");
            }
            return objectMapper.writeValueAsString(parsed);
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalArgumentException("Body JSON inválido");
        }
    }

    private RestClient.RequestHeadersSpec<?> executeRequest(
            RestClient restClient,
            ExternalApiConfigEntity entity,
            String apiKey,
            String additionalHeaderValue) {
        ExternalApiAuthMode authMode = normalizeAuthMode(entity.getAuthMode(), entity.getAuthHeaderName());
        ExternalApiRequestMethod requestMethod = normalizeRequestMethod(entity.getRequestMethod());
        URI uri = buildRequestUri(entity.getBaseUrl(), authMode, entity.getAuthParameterName(), apiKey);

        RestClient.RequestBodySpec request = restClient.method(HttpMethod.valueOf(requestMethod.name())).uri(uri);
        if (authMode == ExternalApiAuthMode.HEADER && apiKey != null) {
            request.header(entity.getAuthHeaderName(), apiKey);
        }
        if (entity.getAdditionalHeaderName() != null && additionalHeaderValue != null) {
            request.header(entity.getAdditionalHeaderName(), additionalHeaderValue);
        }

        if (requestMethod == ExternalApiRequestMethod.POST) {
            String body = entity.getRequestBody();
            JsonNode jsonBody;
            try {
                jsonBody = body == null || body.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(body);
            } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                throw new IllegalArgumentException("Body JSON inválido");
            }
            return request.contentType(MediaType.APPLICATION_JSON).body(jsonBody);
        }
        return request;
    }

    private URI buildRequestUri(
            String baseUrl,
            ExternalApiAuthMode authMode,
            String authParameterName,
            String apiKey) {
        if (authMode != ExternalApiAuthMode.NONE && (apiKey == null || apiKey.isBlank())) {
            throw new IllegalArgumentException("API Key não configurada para o modo de autenticação selecionado");
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl);
        if (authMode == ExternalApiAuthMode.PATH) {
            builder.pathSegment(apiKey);
        } else if (authMode == ExternalApiAuthMode.QUERY) {
            if (authParameterName == null || authParameterName.isBlank()) {
                throw new IllegalArgumentException("Nome do parâmetro de autenticação não configurado");
            }
            builder.queryParam(authParameterName.trim(), apiKey);
        }
        return builder.build().encode(StandardCharsets.UTF_8).toUri();
    }

    private ApiConnectionTestResponse testResult(boolean reachable, Integer statusCode, String message) {
        return ApiConnectionTestResponse.builder()
                .reachable(reachable)
                .statusCode(statusCode)
                .message(message)
                .testedAt(Instant.now())
                .build();
    }

    private Integer countJobs(JsonNode responseBody) {
        if (responseBody == null) {
            return null;
        }
        if (responseBody.isArray()) {
            return responseBody.size();
        }
        if (responseBody.isObject()) {
            for (String field : JOB_ARRAY_FIELDS) {
                JsonNode jobs = responseBody.get(field);
                if (jobs != null && jobs.isArray()) {
                    return jobs.size();
                }
            }
        }
        return null;
    }
}
