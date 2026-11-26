package com.vagafolio.matcher.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.matcher.domain.entity.MatcherJobSnapshotEntity;
import com.vagafolio.matcher.domain.entity.MatcherResumeSnapshotEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class AiMatchScoringClient {

    private static final int MAX_RESUME_CHARS = 6000;
    private static final int MAX_JOB_DESC_CHARS = 3000;

    private final RestClient aiRestClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String apiUrl;
    private final String model;

    public AiMatchScoringClient(
            RestClient aiRestClient,
            ObjectMapper objectMapper,
            @Value("${ai.provider.api-key:}") String apiKey,
            @Value("${ai.provider.url:https://api.openai.com/v1/chat/completions}") String apiUrl,
            @Value("${ai.provider.model:gpt-4o-mini}") String model) {
        this.aiRestClient = aiRestClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.apiUrl = apiUrl;
        this.model = model;
    }

    public boolean isConfigured() {
        return !apiKey.isBlank() && apiUrl != null && !apiUrl.isBlank();
    }

    public Optional<MatchEvaluation> evaluate(MatcherResumeSnapshotEntity resume, MatcherJobSnapshotEntity job) {
        if (!isConfigured()) {
            return Optional.empty();
        }

        try {
            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "temperature", 0.2,
                    "messages", List.of(
                            Map.of("role", "system", "content", buildSystemPrompt()),
                            Map.of("role", "user", "content", buildUserPrompt(resume, job))
                    )
            );

            String rawResponse = aiRestClient.post()
                    .uri(apiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            return parseResponse(rawResponse);
        } catch (Exception ex) {
            log.warn("Falha ao consultar provedor de IA para vaga '{}' (jobId={}): {}. Usando fallback heurístico.",
                    job.getTitle(), job.getJobId(), ex.getMessage());
            return Optional.empty();
        }
    }

    Optional<MatchEvaluation> parseResponse(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            return Optional.empty();
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                return Optional.empty();
            }

            String cleanedJson = stripMarkdownFences(content);
            JsonNode result = objectMapper.readTree(cleanedJson);
            if (!result.has("score")) {
                return Optional.empty();
            }

            int score = MatchEvaluation.clampScore((int) Math.round(result.get("score").asDouble()));
            String reason = result.path("reason").asText("Avaliação gerada por IA.").trim();
            if (reason.isBlank()) {
                reason = "Avaliação gerada por IA.";
            }
            return Optional.of(new MatchEvaluation(score, reason));
        } catch (Exception ex) {
            log.warn("Resposta da IA em formato inesperado: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    private String buildSystemPrompt() {
        return "Você é um especialista em recrutamento de tecnologia no Brasil focado em candidatos buscando "
                + "primeira oportunidade (Estágio ou Júnior), com preferência por vagas em São Paulo Capital ou 100% Remotas. "
                + "Avalie a aderência do currículo à vaga considerando competências técnicas, nível da vaga e localidade/modalidade. "
                + "Responda EXCLUSIVAMENTE com um JSON válido no formato {\"score\": <inteiro de 0 a 5>, \"reason\": \"<explicação objetiva em português>\"}.";
    }

    private String buildUserPrompt(MatcherResumeSnapshotEntity resume, MatcherJobSnapshotEntity job) {
        String resumeText = truncate(resume.getExtractedText(), MAX_RESUME_CHARS);
        String jobDesc = truncate(job.getDescription(), MAX_JOB_DESC_CHARS);

        return """
                === VAGA ===
                Título: %s
                Empresa: %s
                Localidade: %s
                São Paulo Capital: %s
                Modalidade: %s
                Nível: %s
                Descrição:
                %s

                === CURRÍCULO ===
                Skills detectadas: %s
                Texto:
                %s
                """.formatted(
                nullSafe(job.getTitle()),
                nullSafe(job.getCompany()),
                nullSafe(job.getLocation()),
                job.isSpCapital() ? "Sim" : "Não",
                job.getWorkMode() != null ? job.getWorkMode().name() : "N/A",
                job.getLevel() != null ? job.getLevel().name() : "N/A",
                jobDesc,
                nullSafe(resume.getSkillsJson()),
                resumeText
        );
    }

    private String stripMarkdownFences(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            int firstNewLine = trimmed.indexOf('\n');
            if (firstNewLine > 0) {
                trimmed = trimmed.substring(firstNewLine + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private String truncate(String value, int maxChars) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxChars ? value : value.substring(0, maxChars);
    }

    private String nullSafe(String value) {
        return value != null ? value : "";
    }
}
