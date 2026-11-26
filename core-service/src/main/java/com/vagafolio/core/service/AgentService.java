package com.vagafolio.core.service;

import com.vagafolio.core.domain.entity.ResumeEntity;
import com.vagafolio.core.dto.agent.AgentChatRequest;
import com.vagafolio.core.dto.agent.AgentChatResponse;
import com.vagafolio.core.dto.agent.AgentRecommendationItem;
import com.vagafolio.core.dto.agent.AgentSummaryResponse;
import com.vagafolio.core.dto.job.JobCardResponse;
import com.vagafolio.core.repository.ResumeRepository;
import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AgentService {

    private static final int MATCH_THRESHOLD = 3;
    private static final int MAX_RECOMMENDATIONS = 5;

    private final JobService jobService;
    private final ResumeRepository resumeRepository;

    @Transactional(readOnly = true)
    public AgentSummaryResponse getSummary(UUID userId) {
        List<JobCardResponse> jobs = jobService.listJobs(userId, null, null, null, null);
        long totalJobs = jobs.size();
        long matchedJobsCount = jobs.stream()
                .filter(job -> job.getScore() != null && job.getScore() >= MATCH_THRESHOLD)
                .count();

        double averageScore = jobs.isEmpty()
                ? 0.0
                : Math.round(jobs.stream()
                        .mapToInt(job -> job.getScore() != null ? job.getScore() : 0)
                        .average()
                        .orElse(0.0) * 100.0) / 100.0;

        List<AgentRecommendationItem> recommendations = pickTopRecommendations(jobs);

        return AgentSummaryResponse.builder()
                .totalJobs(totalJobs)
                .matchedJobsCount(matchedJobsCount)
                .averageScore(averageScore)
                .recommendations(recommendations)
                .build();
    }

    @Transactional(readOnly = true)
    public AgentChatResponse chat(UUID userId, AgentChatRequest request) {
        List<JobCardResponse> jobs = jobService.listJobs(userId, null, null, null, null);
        Optional<ResumeEntity> resumeOpt = resumeRepository.findByUserId(userId);

        long totalJobs = jobs.size();
        long matchedJobsCount = jobs.stream()
                .filter(job -> job.getScore() != null && job.getScore() >= MATCH_THRESHOLD)
                .count();

        String question = request.getMessage().toLowerCase(Locale.ROOT);
        List<JobCardResponse> filtered = filterForQuestion(jobs, question);
        List<AgentRecommendationItem> recommendations = pickTopRecommendations(filtered.isEmpty() ? jobs : filtered);

        String reply = buildReply(question, totalJobs, matchedJobsCount, jobs, filtered, recommendations, resumeOpt.orElse(null));

        return AgentChatResponse.builder()
                .reply(reply)
                .totalJobs(totalJobs)
                .matchedJobsCount(matchedJobsCount)
                .recommendations(recommendations)
                .build();
    }

    private List<JobCardResponse> filterForQuestion(List<JobCardResponse> jobs, String question) {
        return jobs.stream()
                .filter(job -> {
                    boolean matches = true;
                    if (question.contains("remot")) {
                        matches &= job.getWorkMode() == WorkMode.REMOTO;
                    }
                    if (question.contains("são paulo") || question.contains("sao paulo") || question.contains("sp")) {
                        matches &= job.isSpCapital();
                    }
                    if (question.contains("estágio") || question.contains("estagio")) {
                        matches &= job.getLevel() == JobLevel.ESTAGIO;
                    } else if (question.contains("júnior") || question.contains("junior")) {
                        matches &= job.getLevel() == JobLevel.JUNIOR;
                    }
                    return matches;
                })
                .toList();
    }

    private List<AgentRecommendationItem> pickTopRecommendations(List<JobCardResponse> jobs) {
        return jobs.stream()
                .filter(job -> job.getScore() != null && job.getScore() >= MATCH_THRESHOLD)
                .limit(MAX_RECOMMENDATIONS)
                .map(this::toRecommendation)
                .toList();
    }

    private AgentRecommendationItem toRecommendation(JobCardResponse job) {
        return AgentRecommendationItem.builder()
                .jobId(job.getId())
                .title(job.getTitle())
                .company(job.getCompany())
                .location(job.getLocation())
                .workMode(job.getWorkMode())
                .level(job.getLevel())
                .score(job.getScore())
                .reason(job.getMatchReason())
                .applyUrl(job.getApplyUrl())
                .build();
    }

    private String buildReply(
            String question,
            long totalJobs,
            long matchedJobsCount,
            List<JobCardResponse> allJobs,
            List<JobCardResponse> filtered,
            List<AgentRecommendationItem> recommendations,
            ResumeEntity resume) {

        if (isGreeting(question)) {
            StringBuilder greeting = new StringBuilder(String.format(
                    "Olá! Sou seu agente de vagas. Seu radar tem %d vaga(s), com %d em Match >= 3/5. ",
                    totalJobs, matchedJobsCount));
            if (resume == null) {
                greeting.append("Envie seu currículo para personalizar as recomendações. ");
            }
            greeting.append(totalJobs == 0
                    ? "Quando surgirem oportunidades, posso ajudar a avaliar a compatibilidade."
                    : "Posso ajudar a priorizar as oportunidades.");
            greeting.append(" Pergunte sobre estágio, vagas júnior, trabalho remoto ou São Paulo.");
            return greeting.toString();
        }

        if (totalJobs == 0) {
            return "Ainda não há vagas registradas no seu radar. Assim que o serviço de ingestão capturar oportunidades de e-mail ou APIs externas, você verá os resultados aqui.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(
                "No seu radar atual existem %d vaga(s), sendo %d com compatibilidade alta (Match >= 3/5). ",
                totalJobs, matchedJobsCount));

        if (resume == null) {
            sb.append("Você ainda não enviou um currículo; faça o upload para que o analisador calcule o score personalizado. ");
        } else {
            sb.append(String.format("Seu currículo ativo (%s) está sendo usado como base. ", resume.getFileName()));
        }

        if (question.contains("remot") || question.contains("sp") || question.contains("estágio") || question.contains("estagio") || question.contains("júnior") || question.contains("junior")) {
            long filteredMatched = filtered.stream()
                    .filter(j -> j.getScore() != null && j.getScore() >= MATCH_THRESHOLD)
                    .count();
            sb.append(String.format("Para o recorte da sua pergunta, encontrei %d vaga(s) (%d com Match >= 3). ", filtered.size(), filteredMatched));
        }

        if (!recommendations.isEmpty()) {
            sb.append("Principais recomendações: ");
            String topList = recommendations.stream()
                    .limit(3)
                    .map(r -> String.format("%s na %s (Score %d/5)", r.getTitle(), r.getCompany(), r.getScore()))
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("");
            sb.append(topList).append(".");
        } else {
            long remoteCount = allJobs.stream().filter(j -> j.getWorkMode() == WorkMode.REMOTO).count();
            sb.append(String.format("Ainda não há vagas com Match >= 3 calculado (há %d vaga(s) remotas disponíveis).", remoteCount));
        }

        return sb.toString();
    }

    private boolean isGreeting(String question) {
        return question.matches(".*\\b(oi|olá|ola|bom dia|boa tarde|boa noite)\\b.*");
    }
}
