package com.vagafolio.core.service;

import com.vagafolio.core.domain.entity.JobMatchEntity;
import com.vagafolio.core.domain.entity.JobOpportunityEntity;
import com.vagafolio.core.dto.job.JobCardResponse;
import com.vagafolio.core.repository.JobMatchRepository;
import com.vagafolio.core.repository.JobOpportunityRepository;
import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobService {

    private static final Set<JobLevel> PRIORITY_DEFAULT_LEVELS = Set.of(JobLevel.ESTAGIO, JobLevel.JUNIOR);

    private final JobOpportunityRepository jobOpportunityRepository;
    private final JobMatchRepository jobMatchRepository;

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
                .externalId(job.getExternalId())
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
}
