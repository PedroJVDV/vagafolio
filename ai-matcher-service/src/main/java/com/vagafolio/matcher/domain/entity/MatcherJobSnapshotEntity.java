package com.vagafolio.matcher.domain.entity;

import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "matcher_job_snapshots", schema = "matcher")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatcherJobSnapshotEntity {

    @Id
    @Column(name = "job_id", nullable = false)
    private UUID jobId;

    @Column(name = "external_id")
    private String externalId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "company")
    private String company;

    @Column(name = "location")
    private String location;

    @Column(name = "is_sp_capital", nullable = false)
    private boolean isSpCapital;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode")
    private WorkMode workMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "level")
    private JobLevel level;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "target_user_id")
    private UUID targetUserId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
