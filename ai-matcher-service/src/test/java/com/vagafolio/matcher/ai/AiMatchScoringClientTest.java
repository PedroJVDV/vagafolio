package com.vagafolio.matcher.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.matcher.domain.entity.MatcherJobSnapshotEntity;
import com.vagafolio.matcher.domain.entity.MatcherResumeSnapshotEntity;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AiMatchScoringClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldReturnEmptyWhenApiKeyIsBlank() {
        AiMatchScoringClient client = new AiMatchScoringClient(
                RestClient.builder().build(),
                objectMapper,
                "",
                "https://api.openai.com/v1/chat/completions",
                "gpt-4o-mini"
        );

        assertThat(client.isConfigured()).isFalse();
        Optional<MatchEvaluation> result = client.evaluate(
                MatcherResumeSnapshotEntity.builder().userId(UUID.randomUUID()).extractedText("Java").skillsJson("[\"Java\"]").build(),
                MatcherJobSnapshotEntity.builder().jobId(UUID.randomUUID()).title("Estágio Java").build()
        );
        assertThat(result).isEmpty();
    }

    @Test
    void shouldClampScoreAndStripMarkdownFencesWhenParsingResponse() {
        AiMatchScoringClient client = new AiMatchScoringClient(
                RestClient.builder().build(),
                objectMapper,
                "test-key",
                "https://api.openai.com/v1/chat/completions",
                "gpt-4o-mini"
        );

        String response = """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "```json\\n{\\"score\\": 9, \\"reason\\": \\"Ótima aderência para estágio remoto.\\"}\\n```"
                      }
                    }
                  ]
                }
                """;

        Optional<MatchEvaluation> parsed = client.parseResponse(response);
        assertThat(parsed).isPresent();
        assertThat(parsed.get().score()).isEqualTo(5);
        assertThat(parsed.get().reason()).isEqualTo("Ótima aderência para estágio remoto.");
    }
}
