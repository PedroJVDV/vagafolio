package com.vagafolio.matcher.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "matcher_resume_snapshots", schema = "matcher")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatcherResumeSnapshotEntity {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "extracted_text", columnDefinition = "TEXT", nullable = false)
    private String extractedText;

    @Column(name = "skills_json", columnDefinition = "TEXT", nullable = false)
    private String skillsJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
