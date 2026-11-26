package com.vagafolio.core.dto.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentChatResponse {
    private String reply;
    private long totalJobs;
    private long matchedJobsCount;
    private List<AgentRecommendationItem> recommendations;
}
