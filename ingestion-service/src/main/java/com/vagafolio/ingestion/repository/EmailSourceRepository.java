package com.vagafolio.ingestion.repository;

import com.vagafolio.ingestion.domain.entity.EmailSourceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmailSourceRepository extends JpaRepository<EmailSourceEntity, UUID> {

    List<EmailSourceEntity> findByActiveTrue();
}
