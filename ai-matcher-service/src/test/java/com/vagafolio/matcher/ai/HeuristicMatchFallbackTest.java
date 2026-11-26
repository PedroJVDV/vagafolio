package com.vagafolio.matcher.ai;

import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import com.vagafolio.matcher.domain.entity.MatcherJobSnapshotEntity;
import com.vagafolio.matcher.parser.ResumeTextExtractor;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HeuristicMatchFallbackTest {

    private final HeuristicMatchFallback fallback = new HeuristicMatchFallback(new ResumeTextExtractor());

    @Test
    void shouldScoreHighForEntryLevelRemoteJobWithMatchingSkills() {
        MatcherJobSnapshotEntity job = MatcherJobSnapshotEntity.builder()
                .jobId(UUID.randomUUID())
                .title("Estágio em Desenvolvimento Java")
                .description("Buscamos pessoa para atuar com Java, Spring Boot, SQL e Git.")
                .level(JobLevel.ESTAGIO)
                .workMode(WorkMode.REMOTO)
                .isSpCapital(false)
                .build();

        MatchEvaluation eval = fallback.evaluate(
                List.of("Java", "Spring", "SQL", "Git"),
                "Java Spring SQL Git",
                job
        );

        assertThat(eval.score()).isEqualTo(5);
        assertThat(eval.reason()).contains("Pontos fortes").contains("ESTAGIO").contains("Remota");
    }

    @Test
    void shouldScoreLowForSeniorOnsiteOutsideSpWithMissingSkills() {
        MatcherJobSnapshotEntity job = MatcherJobSnapshotEntity.builder()
                .jobId(UUID.randomUUID())
                .title("Desenvolvedor Sênior .NET")
                .description("Experiência avançada com C#, .NET, Kubernetes e AWS.")
                .level(JobLevel.SENIOR)
                .workMode(WorkMode.PRESENCIAL)
                .isSpCapital(false)
                .build();

        MatchEvaluation eval = fallback.evaluate(
                List.of("HTML", "CSS"),
                "HTML CSS",
                job
        );

        assertThat(eval.score()).isBetween(0, 1);
        assertThat(eval.reason()).contains("Lacunas").contains("SENIOR");
    }
}
