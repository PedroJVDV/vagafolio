package com.vagafolio.core.service;

import com.vagafolio.core.config.EncryptionService;
import com.vagafolio.core.domain.entity.EmailIntegrationConfigEntity;
import com.vagafolio.core.dto.email.EmailConfigRequest;
import com.vagafolio.core.dto.email.EmailConfigResponse;
import com.vagafolio.core.exception.ResourceNotFoundException;
import com.vagafolio.core.repository.EmailIntegrationConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmailConfigService {

    private final EmailIntegrationConfigRepository repository;
    private final EncryptionService encryptionService;

    @Transactional(readOnly = true)
    public EmailConfigResponse getMyConfig(UUID userId) {
        EmailIntegrationConfigEntity entity = repository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Integração de e-mail não configurada"));
        return toResponse(entity);
    }

    @Transactional
    public EmailConfigResponse upsert(UUID userId, EmailConfigRequest request) {
        EmailIntegrationConfigEntity entity = repository.findByUserId(userId)
                .orElseGet(() -> EmailIntegrationConfigEntity.builder().userId(userId).build());

        entity.setImapHost(request.getImapHost().trim());
        entity.setImapPort(request.getImapPort());
        entity.setEmailAddress(request.getEmailAddress().trim().toLowerCase());
        entity.setEncryptedCredential(encryptionService.encrypt(request.getCredential().trim()));
        entity.setAuthType(request.getAuthType());
        entity.setActive(request.isActive());

        EmailIntegrationConfigEntity saved = repository.save(entity);
        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID userId) {
        EmailIntegrationConfigEntity entity = repository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Integração de e-mail não configurada"));
        repository.delete(entity);
    }

    private EmailConfigResponse toResponse(EmailIntegrationConfigEntity entity) {
        boolean configured = entity.getEncryptedCredential() != null && !entity.getEncryptedCredential().isBlank();
        return EmailConfigResponse.builder()
                .id(entity.getId())
                .imapHost(entity.getImapHost())
                .imapPort(entity.getImapPort())
                .emailAddress(entity.getEmailAddress())
                .authType(entity.getAuthType())
                .active(entity.isActive())
                .credentialConfigured(configured)
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
