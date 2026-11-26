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
public class ResumeUploadedEvent {
    private UUID resumeId;
    private UUID userId;
    private String fileName;
    private String contentType;
    private String fileBytesBase64;
    private Instant uploadedAt;
}
