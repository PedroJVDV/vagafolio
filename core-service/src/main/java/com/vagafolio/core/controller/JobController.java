package com.vagafolio.core.controller;

import com.vagafolio.core.config.UserPrincipal;
import com.vagafolio.core.dto.job.JobCardResponse;
import com.vagafolio.core.service.JobService;
import com.vagafolio.events.enums.JobLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @GetMapping
    public ResponseEntity<List<JobCardResponse>> listJobs(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Boolean spCapitalOnly,
            @RequestParam(required = false) Boolean remoteOnly,
            @RequestParam(required = false) List<JobLevel> levels,
            @RequestParam(required = false) Integer minScore) {
        List<JobCardResponse> jobs = jobService.listJobs(
                principal.getId(), spCapitalOnly, remoteOnly, levels, minScore);
        return ResponseEntity.ok(jobs);
    }
}
