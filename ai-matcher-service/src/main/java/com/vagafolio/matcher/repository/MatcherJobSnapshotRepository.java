package com.vagafolio.matcher.repository;

import com.vagafolio.matcher.domain.entity.MatcherJobSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MatcherJobSnapshotRepository extends JpaRepository<MatcherJobSnapshotEntity, UUID> {

    @Query("SELECT j FROM MatcherJobSnapshotEntity j WHERE j.targetUserId IS NULL OR j.targetUserId = :userId")
    List<MatcherJobSnapshotEntity> findEligibleForUser(@Param("userId") UUID userId);
}
