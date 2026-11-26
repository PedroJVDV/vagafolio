package com.vagafolio.matcher.repository;

import com.vagafolio.matcher.domain.entity.MatcherResumeSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MatcherResumeSnapshotRepository extends JpaRepository<MatcherResumeSnapshotEntity, UUID> {
}
