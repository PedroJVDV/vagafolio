package com.vagafolio.matcher.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.events.dto.JobIngestedEvent;
import com.vagafolio.events.dto.JobMatchResultEvent;
import com.vagafolio.events.dto.ResumeUploadedEvent;
import com.vagafolio.matcher.ai.AiMatchScoringClient;
import com.vagafolio.matcher.ai.HeuristicMatchFallback;
import com.vagafolio.matcher.ai.MatchEvaluation;
import com.vagafolio.matcher.domain.entity.MatcherJobSnapshotEntity;
import com.vagafolio.matcher.domain.entity.MatcherResumeSnapshotEntity;
import com.vagafolio.matcher.messaging.MatchResultPublisher;
import com.vagafolio.matcher.parser.ResumeTextExtractor;
import com.vagafolio.matcher.repository.MatcherJobSnapshotRepository;
import com.vagafolio.matcher.repository.MatcherResumeSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MatchingService {

    private final MatcherResumeSnapshotRepository resumeRepository;
    private final MatcherJobSnapshotRepository jobRepository;
    private final ResumeTextExtractor resumeTextExtractor;
    private final AiMatchScoringClient aiMatchScoringClient;
    private final HeuristicMatchFallback heuristicMatchFallback;
    private final MatchResultPublisher matchResultPublisher;
    private final ObjectMapper objectMapper;

    @Transactional
    public void processResumeUploaded(ResumeUploadedEvent event) {
        if (event == null || event.getUserId() == null) {
            log.warn("ResumeUploadedEvent ignorado por ausência de userId.");
            return;
        }

        byte[] fileBytes = decodeBase64(event.getFileBytesBase64());
        String extractedText = resumeTextExtractor.extractText(event.getFileName(), event.getContentType(), fileBytes);
        List<String> skills = resumeTextExtractor.extractSkills(extractedText);

        MatcherResumeSnapshotEntity snapshot = MatcherResumeSnapshotEntity.builder()
                .userId(event.getUserId())
                .extractedText(extractedText)
                .skillsJson(serializeSkills(skills))
                .updatedAt(Instant.now())
                .build();

        resumeRepository.save(snapshot);

        List<MatcherJobSnapshotEntity> eligibleJobs = jobRepository.findEligibleForUser(event.getUserId());
        log.info("Currículo salvo para userId={}. Recalculando match para {} vaga(s) elegível(eis).",
                event.getUserId(), eligibleJobs.size());

        for (MatcherJobSnapshotEntity job : eligibleJobs) {
            evaluateAndPublish(snapshot, skills, job);
        }
    }

    @Transactional
    public void processJobIngested(JobIngestedEvent event) {
        if (event == null) {
            return;
        }

        UUID jobId = resolveJobId(event);
        MatcherJobSnapshotEntity jobSnapshot = MatcherJobSnapshotEntity.builder()
                .jobId(jobId)
                .externalId(event.getExternalId())
                .title(event.getTitle() != null ? event.getTitle() : "Sem título")
                .company(event.getCompany())
                .location(event.getLocation())
                .isSpCapital(event.isSpCapital())
                .workMode(event.getWorkMode())
                .level(event.getLevel())
                .description(event.getDescription())
                .targetUserId(event.getTargetUserId())
                .updatedAt(Instant.now())
                .build();

        jobRepository.save(jobSnapshot);

        List<MatcherResumeSnapshotEntity> targetResumes;
        if (event.getTargetUserId() != null) {
            targetResumes = resumeRepository.findById(event.getTargetUserId())
                    .map(List::of)
                    .orElse(List.of());
        } else {
            targetResumes = resumeRepository.findAll();
        }

        log.info("Vaga salva (jobId={}, externalId={}). Calculando match para {} currículo(s).",
                jobId, event.getExternalId(), targetResumes.size());

        for (MatcherResumeSnapshotEntity resume : targetResumes) {
            List<String> skills = deserializeSkills(resume.getSkillsJson());
            evaluateAndPublish(resume, skills, jobSnapshot);
        }
    }

    private void evaluateAndPublish(
            MatcherResumeSnapshotEntity resume,
            List<String> skills,
            MatcherJobSnapshotEntity job) {
        MatchEvaluation evaluation = aiMatchScoringClient.evaluate(resume, job)
                .orElseGet(() -> heuristicMatchFallback.evaluate(skills, resume.getExtractedText(), job));

        JobMatchResultEvent resultEvent = JobMatchResultEvent.builder()
                .userId(resume.getUserId())
                .jobId(job.getJobId())
                .score(MatchEvaluation.clampScore(evaluation.score()))
                .reason(evaluation.reason())
                .calculatedAt(Instant.now())
                .build();

        matchResultPublisher.publish(resultEvent);
    }

    private byte[] decodeBase64(String base64) {
        if (base64 == null || base64.isBlank()) {
            return new byte[0];
        }
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException ex) {
            log.warn("Conteúdo Base64 inválido no ResumeUploadedEvent: {}", ex.getMessage());
            return new byte[0];
        }
    }

    private UUID resolveJobId(JobIngestedEvent event) {
        String externalId = event.getExternalId();
        if (externalId != null && !externalId.isBlank()) {
            try {
                return UUID.fromString(externalId.trim());
            } catch (IllegalArgumentException ignored) {
                return UUID.nameUUIDFromBytes(externalId.trim().getBytes(StandardCharsets.UTF_8));
            }
        }
        String composite = String.valueOf(event.getTitle()) + "|" + event.getCompany() + "|" + event.getLocation();
        return UUID.nameUUIDFromBytes(composite.getBytes(StandardCharsets.UTF_8));
    }

    private String serializeSkills(List<String> skills) {
        try {
            return objectMapper.writeValueAsString(skills);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private List<String> deserializeSkills(String skillsJson) {
        if (skillsJson == null || skillsJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(skillsJson, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }
}
