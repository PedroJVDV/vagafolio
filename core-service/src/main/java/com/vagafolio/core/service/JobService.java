package com.vagafolio.core.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.core.domain.entity.JobMatchEntity;
import com.vagafolio.core.domain.entity.JobOpportunityEntity;
import com.vagafolio.core.domain.enums.UserRole;
import com.vagafolio.core.dto.job.JobCardResponse;
import com.vagafolio.core.dto.job.JobDetailResponse;
import com.vagafolio.core.repository.JobMatchRepository;
import com.vagafolio.core.repository.JobOpportunityRepository;
import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobService {

    private static final Set<JobLevel> PRIORITY_DEFAULT_LEVELS = Set.of(JobLevel.ESTAGIO, JobLevel.JUNIOR);
    private static final List<String> SENSITIVE_ATTRIBUTE_KEY_PARTS =
            List.of("key", "token", "password", "secret", "credential");

    private final JobOpportunityRepository jobOpportunityRepository;
    private final JobMatchRepository jobMatchRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<JobCardResponse> listJobs(
            UUID userId,
            Boolean spCapitalOnly,
            Boolean remoteOnly,
            List<JobLevel> levels,
            Integer minScore) {

        List<JobOpportunityEntity> visibleJobs = jobOpportunityRepository.findVisibleForUser(userId);
        Map<UUID, JobMatchEntity> matchesByJobId = jobMatchRepository.findByUserId(userId)
                .stream()
                .collect(Collectors.toMap(JobMatchEntity::getJobId, Function.identity(), (a, b) -> a));

        boolean filterByLevels = levels != null && !levels.isEmpty();
        Set<JobLevel> allowedLevels = filterByLevels ? new HashSet<>(levels) : Set.of();

        return visibleJobs.stream()
                .filter(job -> !Boolean.TRUE.equals(spCapitalOnly) || job.isSpCapital())
                .filter(job -> !Boolean.TRUE.equals(remoteOnly) || job.getWorkMode() == WorkMode.REMOTO)
                .filter(job -> !filterByLevels || allowedLevels.contains(job.getLevel()))
                .map(job -> toCardResponse(job, matchesByJobId.get(job.getId())))
                .filter(card -> minScore == null || card.getScore() >= minScore)
                .sorted(buildComparator(!filterByLevels))
                .toList();
    }

    @Transactional(readOnly = true)
    public JobDetailResponse getJob(UUID userId, UUID jobId, UserRole role) {
        JobOpportunityEntity job = jobOpportunityRepository.findVisibleJobById(jobId, userId)
                .orElseThrow(() -> new com.vagafolio.core.exception.ResourceNotFoundException("Vaga não encontrada"));
        JobMatchEntity match = jobMatchRepository.findByUserIdAndJobId(userId, job.getId()).orElse(null);
        return toDetailResponse(job, match, role == UserRole.ADMIN);
    }

    private Comparator<JobCardResponse> buildComparator(boolean prioritizeEntryLevels) {
        Comparator<JobCardResponse> comparator = Comparator.comparing(
                JobCardResponse::getScore,
                Comparator.nullsLast(Comparator.reverseOrder())
        );

        if (prioritizeEntryLevels) {
            comparator = comparator.thenComparing(
                    card -> card.getLevel() != null && PRIORITY_DEFAULT_LEVELS.contains(card.getLevel()) ? 0 : 1
            );
        }

        return comparator.thenComparing(
                card -> card.getPublishedAt() != null ? card.getPublishedAt() : Instant.EPOCH,
                Comparator.reverseOrder()
        );
    }

    private JobCardResponse toCardResponse(JobOpportunityEntity job, JobMatchEntity match) {
        int score = match != null && match.getScore() != null ? match.getScore() : 0;
        String reason = match != null ? match.getReason() : null;

        return JobCardResponse.builder()
                .id(job.getId())
                .title(job.getTitle())
                .company(job.getCompany())
                .location(job.getLocation())
                .spCapital(job.isSpCapital())
                .workMode(job.getWorkMode())
                .level(job.getLevel())
                .sourceType(job.getSourceType())
                .sourceName(job.getSourceName())
                .applyUrl(job.getApplyUrl())
                .description(job.getDescription())
                .publishedAt(job.getPublishedAt())
                .score(score)
                .matchReason(reason)
                .build();
    }

    private JobDetailResponse toDetailResponse(
            JobOpportunityEntity job,
            JobMatchEntity match,
            boolean includeAdminMetadata) {
        int score = match != null && match.getScore() != null ? match.getScore() : 0;
        String reason = match != null ? match.getReason() : null;

        JobDetailResponse.JobDetailResponseBuilder response = JobDetailResponse.builder()
                .id(job.getId())
                .title(job.getTitle())
                .company(job.getCompany())
                .location(job.getLocation())
                .spCapital(job.isSpCapital())
                .workMode(job.getWorkMode())
                .level(job.getLevel())
                .sourceType(job.getSourceType())
                .sourceName(job.getSourceName())
                .applyUrl(job.getApplyUrl())
                .description(job.getDescription())
                .publishedAt(job.getPublishedAt())
                .score(score)
                .matchReason(reason);

        if (includeAdminMetadata) {
            response.adminMetadata(JobDetailResponse.AdminMetadata.builder()
                    .externalId(job.getExternalId())
                    .attributes(parseAttributes(job.getAttributesJson(), job.getId()))
                    .build());
        }

        return response.build();
    }

    private Map<String, String> parseAttributes(String attributesJson, UUID jobId) {
        if (attributesJson == null || attributesJson.isBlank()) {
            return Map.of();
        }
        try {
            Map<String, String> attributes = objectMapper.readValue(attributesJson, new TypeReference<>() {});
            Map<String, String> sanitizedAttributes = new LinkedHashMap<>();
            attributes.forEach((key, value) -> {
                if (!isSensitiveAttributeKey(key)) {
                    sanitizedAttributes.put(key, value);
                }
            });
            return sanitizedAttributes;
        } catch (Exception ex) {
            log.warn("Não foi possível interpretar os atributos armazenados da vaga id={} exceptionType={}",
                    jobId, ex.getClass().getSimpleName());
            return Map.of();
        }
    }

    private boolean isSensitiveAttributeKey(String key) {
        if (key == null) {
            return false;
        }
        String normalizedKey = key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return SENSITIVE_ATTRIBUTE_KEY_PARTS.stream().anyMatch(normalizedKey::contains);
    }
}
