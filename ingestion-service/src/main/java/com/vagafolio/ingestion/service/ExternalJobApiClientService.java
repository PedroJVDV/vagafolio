package com.vagafolio.ingestion.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.events.dto.JobIngestedEvent;
import com.vagafolio.events.enums.ExternalApiAuthMode;
import com.vagafolio.events.enums.ExternalApiRequestMethod;
import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.JobSourceType;
import com.vagafolio.events.enums.WorkMode;
import com.vagafolio.ingestion.config.EncryptionService;
import com.vagafolio.ingestion.domain.entity.CachedApiSourceEntity;
import com.vagafolio.ingestion.repository.CachedApiSourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.parser.Parser;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Cliente de APIs externas de vagas.
 * Consulta apenas fontes com enabledForAllUsers = true, valida SSRF e nunca loga credenciais.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalJobApiClientService {

    private static final List<String> ARRAY_WRAPPER_FIELDS = List.of(
            "data", "jobs", "results", "items", "content", "vacancies"
    );
    private static final Pattern SENSITIVE_ATTRIBUTE = Pattern.compile(
            "(?i).*(api.?key|access.?token|refresh.?token|client.?secret|password|credential|authorization).*"
    );

    private final CachedApiSourceRepository cachedApiSourceRepository;
    private final EncryptionService encryptionService;
    private final RestClient externalJobRestClient;
    private final JobPriorityFilterService priorityFilterService;
    private final ObjectMapper objectMapper;

    public List<JobIngestedEvent> fetchAllEnabledSources() {
        List<CachedApiSourceEntity> sources = cachedApiSourceRepository.findByEnabledForAllUsersTrue();
        List<JobIngestedEvent> collected = new ArrayList<>();

        for (CachedApiSourceEntity source : sources) {
            try {
                collected.addAll(fetchFromSource(source));
            } catch (Exception e) {
                log.warn("Falha ao ingerir fonte externa id={}, name={}, causa={}",
                        source.getId(), source.getName(), e.getClass().getSimpleName());
            }
        }
        return collected;
    }

    public List<JobIngestedEvent> fetchFromSource(CachedApiSourceEntity source) {
        if (source == null || !source.isEnabledForAllUsers()) {
            return List.of();
        }

        validateUrlAgainstSsrf(source.getBaseUrl());
        String apiKey = encryptionService.decrypt(source.getEncryptedApiKey());
        String additionalHeaderValue = encryptionService.decrypt(source.getEncryptedAdditionalHeaderValue());

        ExternalApiAuthMode authMode = source.getAuthMode() != null
                ? source.getAuthMode()
                : (source.getAuthHeaderName() != null && !source.getAuthHeaderName().isBlank()
                    ? ExternalApiAuthMode.HEADER
                    : ExternalApiAuthMode.NONE);
        ExternalApiRequestMethod requestMethod = source.getRequestMethod() != null
                ? source.getRequestMethod()
                : ExternalApiRequestMethod.GET;
        URI uri = buildRequestUri(source, authMode, apiKey);

        RestClient.RequestBodySpec request = externalJobRestClient
                .method(HttpMethod.valueOf(requestMethod.name()))
                .uri(uri);
        if (authMode == ExternalApiAuthMode.HEADER && apiKey != null && !apiKey.isBlank()) {
            request.header(source.getAuthHeaderName().trim(), apiKey);
        }
        if (source.getAdditionalHeaderName() != null && additionalHeaderValue != null) {
            request.header(source.getAdditionalHeaderName(), additionalHeaderValue);
        }

        JsonNode root;
        if (requestMethod == ExternalApiRequestMethod.POST) {
            JsonNode body = parseRequestBody(source.getRequestBody());
            root = request.contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
        } else {
            root = request.retrieve().body(JsonNode.class);
        }
        if (root == null) {
            log.info("API externa {} não retornou corpo JSON", source.getName());
            return List.of();
        }

        JsonNode itemsNode = extractItemsArray(root);
        if (itemsNode == null || !itemsNode.isArray()) {
            log.info("Resposta da API externa {} sem lista reconhecida de vagas; campos={}",
                    source.getName(), root.isObject() ? fieldNames(root) : root.getNodeType());
            return List.of();
        }

        List<JobIngestedEvent> events = new ArrayList<>();
        for (JsonNode item : itemsNode) {
            JobIngestedEvent event = mapJsonToEvent(item, source.getName());
            if (event != null) {
                events.add(event);
            }
        }
        log.info("API externa {} retornou {} itens; {} convertidos em vagas",
                source.getName(), itemsNode.size(), events.size());
        return events;
    }

    private List<String> fieldNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    /**
     * Valida URL contra SSRF: exige HTTPS, rejeita userinfo e bloqueia IPs locais/privados/reservados.
     */
    public URI validateUrlAgainstSsrf(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("URL da fonte externa vazia");
        }
        URI uri = URI.create(rawUrl.trim());

        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("Apenas URLs HTTPS são permitidas para fontes externas");
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("Userinfo não permitido na URL");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank() || "localhost".equalsIgnoreCase(host)) {
            throw new IllegalArgumentException("Host inválido ou proibido");
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new IllegalArgumentException("Host não resolvido");
            }
            for (InetAddress addr : addresses) {
                if (isBlockedAddress(addr)) {
                    throw new IllegalArgumentException("Endereço de rede privado ou reservado bloqueado (SSRF)");
                }
            }
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Não foi possível resolver o host da API externa", e);
        }

        return uri;
    }

    private URI buildRequestUri(CachedApiSourceEntity source, ExternalApiAuthMode authMode, String apiKey) {
        if (authMode != ExternalApiAuthMode.NONE && (apiKey == null || apiKey.isBlank())) {
            throw new IllegalArgumentException("API Key não configurada para o modo de autenticação selecionado");
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(source.getBaseUrl());
        if (authMode == ExternalApiAuthMode.PATH) {
            builder.pathSegment(apiKey);
        } else if (authMode == ExternalApiAuthMode.QUERY) {
            String parameterName = source.getAuthParameterName();
            if (parameterName == null || parameterName.isBlank()) {
                throw new IllegalArgumentException("Nome do parâmetro de autenticação não configurado");
            }
            builder.queryParam(parameterName.trim(), apiKey);
        }
        return builder.build().encode(StandardCharsets.UTF_8).toUri();
    }

    private JsonNode parseRequestBody(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            JsonNode body = objectMapper.readTree(rawBody);
            if (body == null || !body.isObject()) {
                throw new IllegalArgumentException("O body da requisição deve ser um objeto JSON");
            }
            return body;
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalArgumentException("Body JSON inválido");
        }
    }

    private boolean isBlockedAddress(InetAddress addr) {
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = addr.getAddress();
        if (bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            // CGNAT 100.64.0.0/10
            if (b0 == 100 && (b1 & 0xC0) == 64) {
                return true;
            }
            // 0.0.0.0/8
            if (b0 == 0) {
                return true;
            }
        } else if (bytes.length == 16) {
            int b0 = bytes[0] & 0xFF;
            // IPv6 ULA fc00::/7
            if ((b0 & 0xFE) == 0xFC) {
                return true;
            }
        }
        return false;
    }

    private JsonNode extractItemsArray(JsonNode root) {
        if (root.isArray()) {
            return root;
        }
        if (root.isObject()) {
            for (String field : ARRAY_WRAPPER_FIELDS) {
                JsonNode candidate = root.get(field);
                if (candidate != null && candidate.isArray()) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private JobIngestedEvent mapJsonToEvent(JsonNode item, String sourceName) {
        String title = firstText(item, "title", "name", "position", "role", "job_title");
        if (title == null || title.isBlank()) {
            return null;
        }

        String company = firstText(item, "company", "companyName", "company_name", "organization", "employer");
        String location = firstText(item, "location", "city", "place", "region");
        String rawWorkMode = firstText(item, "workMode", "work_mode", "modality", "remote", "type");
        String applyUrl = firstText(item, "applyUrl", "apply_url", "url", "link", "redirect_url");
        String description = cleanDescription(firstText(item, "description", "summary", "body", "snippet"));
        String externalId = firstText(item, "externalId", "id", "job_id", "slug");
        if (externalId == null || externalId.isBlank()) {
            externalId = stableHash(sourceName + "|" + title + "|" + company + "|" + applyUrl);
        }

        Instant publishedAt = parseInstant(firstText(item, "publishedAt", "published_at", "createdAt", "created_at", "date"));

        WorkMode workMode = priorityFilterService.classifyWorkMode(rawWorkMode, title, description, location);
        JobLevel level = priorityFilterService.classifyJobLevel(title, description);
        boolean spCapital = priorityFilterService.isSpCapital(location);

        return JobIngestedEvent.builder()
                .externalId(externalId)
                .title(title.trim())
                .company(company != null ? company.trim() : "Empresa não informada")
                .location(location != null ? location.trim() : "")
                .isSpCapital(spCapital)
                .workMode(workMode)
                .level(level)
                .sourceType(JobSourceType.EXTERNAL_API)
                .sourceName(sourceName)
                .applyUrl(applyUrl)
                .description(description)
                .attributes(extractPublicAttributes(item))
                .publishedAt(publishedAt != null ? publishedAt : Instant.now())
                .targetUserId(null)
                .build();
    }

    private Map<String, String> extractPublicAttributes(JsonNode item) {
        Map<String, String> attributes = new LinkedHashMap<>();
        int remainingCharacters = 12000;
        var fields = item.fields();
        while (fields.hasNext() && remainingCharacters > 0) {
            var field = fields.next();
            if (SENSITIVE_ATTRIBUTE.matcher(field.getKey()).matches()
                    || field.getValue() == null
                    || field.getValue().isNull()) {
                continue;
            }

            String value = field.getValue().isContainerNode()
                    ? field.getValue().toString()
                    : cleanDescription(field.getValue().asText());
            value = value.trim();
            if (value.isEmpty()) {
                continue;
            }

            int allowedLength = Math.min(3000, remainingCharacters);
            if (value.length() > allowedLength) {
                value = value.substring(0, allowedLength);
            }
            attributes.put(field.getKey(), value);
            remainingCharacters -= field.getKey().length() + value.length();
        }
        return attributes;
    }

    String cleanDescription(String rawDescription) {
        if (rawDescription == null || rawDescription.isBlank()) {
            return rawDescription;
        }

        String decoded = Parser.unescapeEntities(rawDescription, false);
        decoded = Parser.unescapeEntities(decoded, false);
        String plainText = Jsoup.parseBodyFragment(decoded).text();
        plainText = Parser.unescapeEntities(plainText, false)
                .replace('\u00a0', ' ')
                .replaceAll("[\\t\\x0B\\f\\r ]+", " ")
                .replaceAll(" *\\n *", "\n")
                .trim();
        return plainText.length() > 12000 ? plainText.substring(0, 12000) : plainText;
    }

    private String firstText(JsonNode node, String... fieldNames) {
        for (String field : fieldNames) {
            JsonNode val = node.get(field);
            if (val != null && !val.isNull()) {
                if (val.isBoolean()) {
                    if ("remote".equals(field) && val.asBoolean()) {
                        return "remoto";
                    }
                    continue;
                }
                if (val.isObject() && val.hasNonNull("name")) {
                    return val.get("name").asText();
                }
                String text = val.asText();
                if (text != null && !text.isBlank()) {
                    return text;
                }
            }
        }
        return null;
    }

    private Instant parseInstant(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(raw.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private String stableHash(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 24);
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }
}
