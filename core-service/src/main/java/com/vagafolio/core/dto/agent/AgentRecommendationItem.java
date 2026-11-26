package com.vagafolio.core.dto.agent;

import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentRecommendationItem {
    private UUID jobId;
    private String title;
    private String company;
    private String location;
    private WorkMode workMode;
    private JobLevel level;
    private Integer score;
    private String reason;
    private String applyUrl;
}
