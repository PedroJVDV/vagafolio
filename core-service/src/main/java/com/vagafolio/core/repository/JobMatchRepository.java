package com.vagafolio.core.repository;

import com.vagafolio.core.domain.entity.JobMatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobMatchRepository extends JpaRepository<JobMatchEntity, UUID> {
    Optional<JobMatchEntity> findByUserIdAndJobId(UUID userId, UUID jobId);
    List<JobMatchEntity> findByUserId(UUID userId);
}
