package com.vagafolio.core.repository;

import com.vagafolio.core.domain.entity.JobOpportunityEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobOpportunityRepository extends JpaRepository<JobOpportunityEntity, UUID> {

    Optional<JobOpportunityEntity> findByExternalId(String externalId);

    @Query("""
            SELECT j FROM JobOpportunityEntity j
            WHERE j.id = :jobId AND (j.targetUserId IS NULL OR j.targetUserId = :userId)
            """)
    Optional<JobOpportunityEntity> findVisibleJobById(
            @Param("jobId") UUID jobId,
            @Param("userId") UUID userId
    );

    @Query("""
            SELECT j FROM JobOpportunityEntity j
            WHERE j.targetUserId IS NULL OR j.targetUserId = :userId
            ORDER BY j.publishedAt DESC NULLS LAST
            """)
    List<JobOpportunityEntity> findVisibleForUser(@Param("userId") UUID userId);
}
