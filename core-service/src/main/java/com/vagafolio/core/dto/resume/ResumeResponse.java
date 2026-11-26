package com.vagafolio.core.dto.resume;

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
public class ResumeResponse {
    private UUID id;
    private String fileName;
    private String contentType;
    private String extractedText;
    private String skillsSummary;
    private Instant uploadedAt;
}
