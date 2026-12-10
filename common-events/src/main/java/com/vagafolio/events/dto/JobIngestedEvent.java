package com.vagafolio.events.dto;

import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.JobSourceType;
import com.vagafolio.events.enums.WorkMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobIngestedEvent {
    private String externalId;
    private String title;
    private String company;
    private String location;
    private boolean isSpCapital;
    private WorkMode workMode;
    private JobLevel level;
    private JobSourceType sourceType;
    private String sourceName;
    private String applyUrl;
    private String description;
    private Map<String, String> attributes;
    private Instant publishedAt;
    /** Null quando a vaga é global (disponível para todos os usuários). */
    private UUID targetUserId;
}
