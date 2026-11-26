package com.vagafolio.ingestion.messaging;

import com.vagafolio.events.RabbitMQConstants;
import com.vagafolio.events.dto.ExternalApiConfigSyncEvent;
import com.vagafolio.ingestion.domain.entity.CachedApiSourceEntity;
import com.vagafolio.ingestion.repository.CachedApiSourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Consome eventos de sincronização de APIs externas emitidos pelo core-service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConfigSyncConsumer {

    private final CachedApiSourceRepository cachedApiSourceRepository;

    @RabbitListener(queues = RabbitMQConstants.QUEUE_API_CONFIG_SYNC)
    @Transactional
    public void onConfigSync(ExternalApiConfigSyncEvent event) {
        if (event == null || event.getId() == null) {
            log.warn("Evento ExternalApiConfigSyncEvent inválido ignorado");
            return;
        }

        if (event.isDeleted()) {
            cachedApiSourceRepository.deleteById(event.getId());
            log.info("Fonte externa removida do cache: id={}", event.getId());
            return;
        }

        CachedApiSourceEntity entity = cachedApiSourceRepository.findById(event.getId())
                .orElseGet(() -> CachedApiSourceEntity.builder().id(event.getId()).build());

        entity.setName(event.getName());
        entity.setBaseUrl(event.getBaseUrl());
        entity.setEncryptedApiKey(event.getEncryptedApiKey());
        entity.setAuthHeaderName(event.getAuthHeaderName());
        entity.setAdditionalHeaderName(event.getAdditionalHeaderName());
        entity.setEncryptedAdditionalHeaderValue(event.getEncryptedAdditionalHeaderValue());
        entity.setAuthMode(event.getAuthMode());
        entity.setAuthParameterName(event.getAuthParameterName());
        entity.setRequestMethod(event.getRequestMethod());
        entity.setRequestBody(event.getRequestBody());
        entity.setEnabledForAllUsers(event.isEnabledForAllUsers());
        entity.setUpdatedAt(Instant.now());

        cachedApiSourceRepository.save(entity);
        log.info("Fonte externa sincronizada: id={}, name={}, enabledForAllUsers={}",
                entity.getId(), entity.getName(), entity.isEnabledForAllUsers());
    }
}
