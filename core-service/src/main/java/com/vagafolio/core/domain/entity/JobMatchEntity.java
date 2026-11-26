package com.vagafolio.core.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "job_matches",
    uniqueConstraints = @UniqueConstraint(name = "uk_job_matches_user_job", columnNames = {"user_id", "job_id"})
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobMatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "job_id", nullable = false)
    private UUID jobId;

    @Column(nullable = false)
    private Integer score;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    @PrePersist
    @PreUpdate
    void ensureCalculatedAt() {
        if (this.calculatedAt == null) {
            this.calculatedAt = Instant.now();
        }
    }
}
