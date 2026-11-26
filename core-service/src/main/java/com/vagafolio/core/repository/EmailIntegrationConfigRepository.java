package com.vagafolio.core.repository;

import com.vagafolio.core.domain.entity.EmailIntegrationConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmailIntegrationConfigRepository extends JpaRepository<EmailIntegrationConfigEntity, UUID> {
    Optional<EmailIntegrationConfigEntity> findByUserId(UUID userId);
    void deleteByUserId(UUID userId);
}
