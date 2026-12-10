package com.vagafolio.core.dto.job;

import com.fasterxml.jackson.annotation.JsonInclude;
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
public class JobDetailResponse {
    private UUID id;
    private String title;
    private String company;
    private String location;
    private boolean spCapital;
    private WorkMode workMode;
    private JobLevel level;
    private JobSourceType sourceType;
    private String sourceName;
    private String applyUrl;
    private String description;
    private Instant publishedAt;
    private Integer score;
    private String matchReason;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private AdminMetadata adminMetadata;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdminMetadata {
        private String externalId;
        private Map<String, String> attributes;
    }
}
