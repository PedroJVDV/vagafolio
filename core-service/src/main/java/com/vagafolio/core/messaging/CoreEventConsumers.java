package com.vagafolio.core.messaging;

import com.vagafolio.core.domain.entity.JobMatchEntity;
import com.vagafolio.core.domain.entity.JobOpportunityEntity;
import com.vagafolio.core.repository.JobMatchRepository;
import com.vagafolio.core.repository.JobOpportunityRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.events.RabbitMQConstants;
import com.vagafolio.events.dto.JobIngestedEvent;
import com.vagafolio.events.dto.JobMatchResultEvent;
import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.JobSourceType;
import com.vagafolio.events.enums.WorkMode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class CoreEventConsumers {

    private final JobOpportunityRepository jobOpportunityRepository;
    private final JobMatchRepository jobMatchRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    @RabbitListener(queues = RabbitMQConstants.QUEUE_JOB_INGESTED)
    public void onJobIngested(JobIngestedEvent event) {
        if (event == null || event.getExternalId() == null || event.getExternalId().isBlank()) {
            log.warn("Evento JobIngestedEvent ignorado: externalId ausente");
            return;
        }

        JobOpportunityEntity entity = jobOpportunityRepository.findByExternalId(event.getExternalId())
                .orElseGet(() -> JobOpportunityEntity.builder()
                        .externalId(event.getExternalId())
                        .build());

        entity.setTitle(event.getTitle() != null ? event.getTitle() : "Vaga sem título");
        entity.setCompany(event.getCompany() != null ? event.getCompany() : "Empresa não informada");
        entity.setLocation(event.getLocation());
        entity.setSpCapital(event.isSpCapital());
        entity.setWorkMode(event.getWorkMode() != null ? event.getWorkMode() : WorkMode.PRESENCIAL);
        entity.setLevel(event.getLevel() != null ? event.getLevel() : JobLevel.OUTRO);
        entity.setSourceType(event.getSourceType() != null ? event.getSourceType() : JobSourceType.EXTERNAL_API);
        entity.setSourceName(event.getSourceName());
        entity.setApplyUrl(event.getApplyUrl());
        entity.setDescription(event.getDescription());
        try {
            entity.setAttributesJson(event.getAttributes() == null
                    ? null
                    : objectMapper.writeValueAsString(event.getAttributes()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Não foi possível armazenar os atributos da vaga.", ex);
        }
        entity.setPublishedAt(event.getPublishedAt() != null ? event.getPublishedAt() : Instant.now());
        entity.setTargetUserId(event.getTargetUserId());

        jobOpportunityRepository.save(entity);
        log.debug("Vaga persistida/atualizada via evento: externalId={}", event.getExternalId());
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConstants.QUEUE_JOB_MATCH_RESULT)
    public void onJobMatchResult(JobMatchResultEvent event) {
        if (event == null || event.getUserId() == null || event.getJobId() == null) {
            log.warn("Evento JobMatchResultEvent ignorado: userId ou jobId ausente");
            return;
        }

        int rawScore = event.getScore() != null ? event.getScore() : 0;
        int normalizedScore = Math.max(0, Math.min(5, rawScore));

        JobMatchEntity match = jobMatchRepository.findByUserIdAndJobId(event.getUserId(), event.getJobId())
                .orElseGet(() -> JobMatchEntity.builder()
                        .userId(event.getUserId())
                        .jobId(event.getJobId())
                        .build());

        match.setScore(normalizedScore);
        match.setReason(event.getReason());
        match.setCalculatedAt(event.getCalculatedAt() != null ? event.getCalculatedAt() : Instant.now());

        jobMatchRepository.save(match);
        log.debug("Match persistido: userId={}, jobId={}, score={}", event.getUserId(), event.getJobId(), normalizedScore);
    }
}
