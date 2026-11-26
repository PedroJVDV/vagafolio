package com.vagafolio.core.repository;

import com.vagafolio.core.domain.entity.ExternalApiConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExternalApiConfigRepository extends JpaRepository<ExternalApiConfigEntity, UUID> {
    List<ExternalApiConfigEntity> findAllByOrderByUpdatedAtDesc();
}
