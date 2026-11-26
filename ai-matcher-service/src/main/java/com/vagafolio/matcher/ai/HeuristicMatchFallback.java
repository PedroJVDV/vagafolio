package com.vagafolio.matcher.ai;

import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import com.vagafolio.matcher.domain.entity.MatcherJobSnapshotEntity;
import com.vagafolio.matcher.parser.ResumeTextExtractor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class HeuristicMatchFallback {

    private final ResumeTextExtractor resumeTextExtractor;

    public MatchEvaluation evaluate(List<String> resumeSkills, String resumeText, MatcherJobSnapshotEntity job) {
        Set<String> candidateSkills = new LinkedHashSet<>(resumeSkills != null ? resumeSkills : List.of());
        if (candidateSkills.isEmpty() && resumeText != null && !resumeText.isBlank()) {
            candidateSkills.addAll(resumeTextExtractor.extractSkills(resumeText));
        }

        String jobContent = ((job.getTitle() != null ? job.getTitle() : "") + "\n"
                + (job.getDescription() != null ? job.getDescription() : "")).trim();
        List<String> jobSkills = resumeTextExtractor.extractSkills(jobContent);

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        for (String skill : jobSkills) {
            if (candidateSkills.contains(skill)) {
                matchedSkills.add(skill);
            } else {
                missingSkills.add(skill);
            }
        }

        double score = 0.0;
        if (!jobSkills.isEmpty()) {
            double ratio = (double) matchedSkills.size() / jobSkills.size();
            score += ratio * 3.0;
        } else if (!candidateSkills.isEmpty()) {
            score += 1.5;
        } else {
            score += 0.5;
        }

        JobLevel level = job.getLevel();
        String levelNote;
        if (level == JobLevel.ESTAGIO || level == JobLevel.JUNIOR) {
            score += 1.0;
            levelNote = "Nível (" + level.name() + ") alinhado à primeira oportunidade.";
        } else if (level == JobLevel.PLENO || level == JobLevel.SENIOR) {
            score -= 1.0;
            levelNote = "Nível (" + level.name() + ") acima do foco de entrada (Estágio/Júnior).";
        } else {
            score += 0.5;
            levelNote = "Nível não especificado claramente.";
        }

        boolean locationAligned = job.isSpCapital() || job.getWorkMode() == WorkMode.REMOTO;
        String locationNote;
        if (locationAligned) {
            score += 1.0;
            locationNote = job.getWorkMode() == WorkMode.REMOTO
                    ? "Modalidade 100% Remota."
                    : "Localizada em São Paulo Capital.";
        } else {
            score -= 0.5;
            locationNote = "Modalidade presencial/híbrida fora de São Paulo Capital.";
        }

        int finalScore = MatchEvaluation.clampScore((int) Math.round(score));
        String reason = buildReason(matchedSkills, missingSkills, levelNote, locationNote);
        return new MatchEvaluation(finalScore, reason);
    }

    private String buildReason(
            List<String> matchedSkills,
            List<String> missingSkills,
            String levelNote,
            String locationNote) {
        StringBuilder sb = new StringBuilder();
        if (!matchedSkills.isEmpty()) {
            sb.append("Pontos fortes: ").append(String.join(", ", matchedSkills)).append(". ");
        } else {
            sb.append("Pontos fortes: nenhuma competência técnica da vaga foi identificada diretamente no currículo. ");
        }

        if (!missingSkills.isEmpty()) {
            sb.append("Lacunas: ").append(String.join(", ", missingSkills)).append(". ");
        }

        sb.append(levelNote).append(" ").append(locationNote);
        return sb.toString().trim();
    }
}
