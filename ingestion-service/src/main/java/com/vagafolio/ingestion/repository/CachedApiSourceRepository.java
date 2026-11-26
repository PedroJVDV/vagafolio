package com.vagafolio.ingestion.repository;

import com.vagafolio.ingestion.domain.entity.CachedApiSourceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CachedApiSourceRepository extends JpaRepository<CachedApiSourceEntity, UUID> {

    List<CachedApiSourceEntity> findByEnabledForAllUsersTrue();
}
