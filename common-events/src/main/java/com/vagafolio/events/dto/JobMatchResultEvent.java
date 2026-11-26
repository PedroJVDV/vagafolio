package com.vagafolio.events.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobMatchResultEvent {
    private UUID userId;
    private UUID jobId;
    /** Pontuação de compatibilidade entre 0 e 5. */
    private Integer score;
    private String reason;
    private Instant calculatedAt;
}
